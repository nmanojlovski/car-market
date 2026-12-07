package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.LoginTokens;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.AdminSearchRequest;
import com.manojlovski.carmarket.dto.request.CarPromotionRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.AdminReportResponse;
import com.manojlovski.carmarket.dto.response.AdminStatsResponse;
import com.manojlovski.carmarket.dto.response.CarPhotoResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.Report;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import com.manojlovski.carmarket.model.enums.Role;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarPhotoRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CarSearchRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.repository.ReportRepository;
import com.manojlovski.carmarket.service.AdminService;
import com.manojlovski.carmarket.service.CarPhotoService;
import com.manojlovski.carmarket.service.CarService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Every change made here is logged with the admin's username, so there is a record of who removed or blocked what
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final ImageFiles imageFiles;
    private final CarRepository carRepository;
    private final CarService carService;
    private final CarPhotoService carPhotoService;
    private final CarPhotoRepository carPhotoRepository;
    private final ReportRepository reportRepository;
    private final SecurityContext securityContext;
    private final LoginTokens loginTokens;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminAccountResponse> listAccounts(AdminSearchRequest search) {
        Page<AccountRepository.AdminAccountRow> rows = accountRepository.searchForAdmin(
                likePattern(search.getQ()), PageRequest.of(search.getPage(), search.pageSize()));
        return PageResponse.of(rows.map(AdminServiceImpl::mapRow).getContent(), search.getPage(), search.pageSize(),
                rows.getTotalElements());
    }

    // Admins can't be blocked, the admin's own account included: blocking is for users who misuse the site,
    // and an admin locking out themselves or another admin would need the database to undo
    @Override
    @Transactional
    public AdminAccountResponse blockAccount(String id) {
        Account account = findAccount(id);
        if (account.getRole() == Role.ADMIN) {
            boolean self = account.getId().equals(securityContext.getPrincipal().getAccountId());
            throw new ConflictException(self ? "You can't block yourself" : "Admins can't be blocked");
        }
        if (!account.isBlocked()) {
            account.setBlocked(true);
            // Logged out at once on every browser, not only at the next login
            loginTokens.endAll(account.getId());
            log.info("admin {} blocked account {} ({})", adminName(), account.getId(), forLog(account.getUsername()));
        }
        return mapAccount(account);
    }

    @Override
    @Transactional
    public AdminAccountResponse unblockAccount(String id) {
        Account account = findAccount(id);
        if (account.isBlocked()) {
            account.setBlocked(false);
            log.info("admin {} unblocked account {} ({})", adminName(), account.getId(), forLog(account.getUsername()));
        }
        return mapAccount(account);
    }

    // The public car search, newest first, but with blocked sellers' cars and the seller's name in the text search
    @Override
    @Transactional(readOnly = true)
    public PageResponse<CarResponse> listCars(AdminSearchRequest search) {
        CarSearchRequest carSearch = new CarSearchRequest();
        carSearch.setQ(search.getQ());
        carSearch.setPage(search.getPage());
        carSearch.setSize(search.pageSize());
        return carService.search(carSearch, CarSearchRepository.Options.adminList());
    }

    @Override
    @Transactional
    public CarResponse promoteCar(String id, CarPromotionRequest request) {
        // Locked like a seller's edit (CarServiceImpl.update): saving writes every column, so without the lock
        // one of the two could write back the other's old values
        Car car = carRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + id + " not found"));
        // An admin's choice is for good: on with no end, or off, ending what the seller turned on
        if (request.getHighlighted() != null) {
            car.setHighlighted(request.getHighlighted());
            car.setHighlightedUntil(null);
        }
        if (request.getSponsored() != null) {
            car.setSponsored(request.getSponsored());
            car.setSponsoredUntil(null);
        }
        carRepository.save(car);
        log.info("admin {} set car {} ({} {} {}, seller {}) highlighted={} sponsored={}", adminName(), id, car.getYear(),
                forLog(car.getBrand()), forLog(car.getModel()), forLog(car.getCustomer().getName()), car.isHighlighted(),
                car.isSponsored());
        return carService.findById(id);
    }

    @Override
    @Transactional
    public void deleteCar(String id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + id + " not found"));
        String description = car.getYear() + " " + car.getBrand() + " " + car.getModel();
        String seller = car.getCustomer().getName();
        carService.delete(car);
        log.info("admin {} deleted car {} ({}, seller {})", adminName(), id, forLog(description), forLog(seller));
    }

    // Locked like the seller's own photo changes, so the two can't cross
    @Override
    @Transactional
    public void deleteCarPhoto(String carId, String photoId) {
        Car car = carRepository.findByIdForUpdate(carId)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + carId + " not found"));
        carPhotoService.removePhoto(car, photoId);
        log.info("admin {} deleted photo {} of car {} ({} {} {}, seller {})", adminName(), photoId, carId,
                car.getYear(), forLog(car.getBrand()), forLog(car.getModel()), forLog(car.getCustomer().getName()));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AdminReportResponse> listReports(String status, AdminSearchRequest search) {
        PageRequest pageRequest = PageRequest.of(search.getPage(), search.pageSize());
        Page<Report> reports = "ALL".equalsIgnoreCase(status)
                ? reportRepository.findAllByOrderByCreatedAtDescIdAsc(pageRequest)
                : reportRepository.findByStatusOrderByCreatedAtDescIdAsc(parseStatus(status), pageRequest);
        Map<String, List<CarPhotoResponse>> photos = photosByCar(reports.getContent());
        List<AdminReportResponse> items = reports.getContent().stream()
                .map(report -> mapReport(report, photos))
                .toList();
        return PageResponse.of(items, search.getPage(), search.pageSize(), reports.getTotalElements());
    }

    @Override
    @Transactional
    public AdminReportResponse resolveReport(String id) {
        return handleReport(id, ReportStatus.RESOLVED);
    }

    @Override
    @Transactional
    public AdminReportResponse dismissReport(String id) {
        return handleReport(id, ReportStatus.DISMISSED);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(accountRepository.count(), customerRepository.count(), carRepository.count(),
                accountRepository.countByBlockedTrue(), reportRepository.countByStatus(ReportStatus.OPEN));
    }

    // Records which admin decided and when. A handled report can be handled again, for example to resolve one
    // that was dismissed by mistake.
    private AdminReportResponse handleReport(String id, ReportStatus status) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Report with the id: " + id + " not found"));
        report.setStatus(status);
        report.setHandledBy(accountRepository.getReferenceById(securityContext.getPrincipal().getAccountId()));
        report.setHandledAt(Instant.now());
        log.info("admin {} {} report {} (account {} reported account {})", adminName(),
                status == ReportStatus.RESOLVED ? "resolved" : "dismissed", id,
                report.getReporter() != null ? report.getReporter().getId() : "(deleted)", report.getReportedAccount().getId());
        return mapReport(report, photosByCar(List.of(report)));
    }

    private static ReportStatus parseStatus(String status) {
        try {
            return ReportStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown status: " + status);
        }
    }

    // The photos of the reported cars, with one query, so an admin can remove one from the report itself
    private Map<String, List<CarPhotoResponse>> photosByCar(List<Report> reports) {
        List<String> carIds = reports.stream().map(Report::getCar).filter(Objects::nonNull).map(Car::getId).distinct().toList();
        Map<String, List<CarPhotoResponse>> photos = new HashMap<>();
        if (!carIds.isEmpty()) {
            for (CarPhotoRepository.PhotoRef photo : carPhotoRepository.findRefsByCarIds(carIds)) {
                photos.computeIfAbsent(photo.getCarId(), carId -> new ArrayList<>()).add(CarPhotoResponse.of(photo, imageFiles));
            }
        }
        return photos;
    }

    private static AdminReportResponse mapReport(Report report, Map<String, List<CarPhotoResponse>> photos) {
        AdminReportResponse response = new AdminReportResponse();
        response.setId(report.getId());
        response.setReason(report.getReason());
        response.setDescription(report.getDescription());
        response.setStatus(report.getStatus());
        response.setCreatedAt(report.getCreatedAt());
        Account reporter = report.getReporter();
        if (reporter != null) {
            response.setReporterAccountId(reporter.getId());
            response.setReporterUsername(reporter.getUsername());
            response.setReporterEmail(reporter.getEmail());
        }
        Account reported = report.getReportedAccount();
        response.setReportedAccountId(reported.getId());
        response.setReportedUsername(reported.getUsername());
        response.setReportedEmail(reported.getEmail());
        response.setReportedRole(reported.getRole());
        response.setReportedBlocked(reported.isBlocked());
        if (reported.getCustomer() != null) {
            response.setReportedCustomerId(reported.getCustomer().getId());
            response.setReportedSellerName(reported.getCustomer().getName());
        }
        response.setCarTitle(report.getCarTitle());
        if (report.getCar() != null) {
            response.setCarId(report.getCar().getId());
            List<CarPhotoResponse> carPhotos = photos.getOrDefault(report.getCar().getId(), List.of());
            response.setCarPhotos(carPhotos);
            response.setCarPhotoIds(carPhotos.stream().map(CarPhotoResponse::id).toList());
        }
        if (report.getHandledBy() != null) {
            response.setHandledByUsername(report.getHandledBy().getUsername());
        }
        response.setHandledAt(report.getHandledAt());
        return response;
    }

    private Account findAccount(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Account with the id: " + id + " not found"));
    }

    private String adminName() {
        return forLog(securityContext.getPrincipal().getUsername());
    }

    // Usernames and car names are typed by users. A line break in one could add a made-up line to the log,
    // which is the record of what admins did, so line breaks and tabs are replaced.
    private static String forLog(String text) {
        return text == null ? null : text.replaceAll("[\\r\\n\\t]", "_");
    }

    // A lower-case LIKE pattern for the account search; "%" (everyone) when there's no text
    private static String likePattern(String q) {
        return StringUtils.hasText(q) ? "%" + CarSearchRepository.escapeLike(q.trim().toLowerCase()) + "%" : "%";
    }

    private AdminAccountResponse mapAccount(Account account) {
        AdminAccountResponse response = new AdminAccountResponse();
        response.setId(account.getId());
        response.setUsername(account.getUsername());
        response.setEmail(account.getEmail());
        response.setRole(account.getRole());
        response.setBlocked(account.isBlocked());
        response.setEmailVerified(account.isEmailVerified());
        response.setCreatedAt(account.getCreatedAt());
        Customer customer = account.getCustomer();
        if (customer != null) {
            response.setCustomerId(customer.getId());
            response.setSellerName(customer.getName());
            response.setCarCount(carRepository.countByCustomerId(customer.getId()));
        }
        return response;
    }

    private static AdminAccountResponse mapRow(AccountRepository.AdminAccountRow row) {
        AdminAccountResponse response = new AdminAccountResponse();
        response.setId(row.getId());
        response.setUsername(row.getUsername());
        response.setEmail(row.getEmail());
        response.setRole(row.getRole());
        response.setBlocked(row.getBlocked());
        response.setEmailVerified(row.getEmailVerified());
        response.setCustomerId(row.getCustomerId());
        response.setSellerName(row.getSellerName());
        response.setCarCount(row.getCarCount());
        response.setCreatedAt(row.getCreatedAt());
        return response;
    }
}
