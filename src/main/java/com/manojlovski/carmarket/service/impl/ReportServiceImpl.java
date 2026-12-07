package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.ReportRequest;
import com.manojlovski.carmarket.dto.response.ReportResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Report;
import com.manojlovski.carmarket.model.enums.ReportReason;
import com.manojlovski.carmarket.model.enums.ReportStatus;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.repository.ReportRepository;
import com.manojlovski.carmarket.service.ReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {

    private final ReportRepository reportRepository;
    private final AccountRepository accountRepository;
    private final CarRepository carRepository;
    private final CustomerRepository customerRepository;
    private final SecurityContext securityContext;

    // Reports a listing (and with it its seller) or a seller. Each user can have one open report about the same
    // listing or seller at a time, so reports can't be piled up; a new one is possible once an admin has handled it.
    @Override
    @Transactional
    public ReportResponse createReport(ReportRequest request) {
        securityContext.requireVerifiedEmail();
        if (request.getReason() == ReportReason.PHOTO_CHECK || request.getReason() == ReportReason.PHOTO_REFUSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose another reason");
        }
        boolean aboutCar = StringUtils.hasText(request.getCarId());
        if (aboutCar == StringUtils.hasText(request.getSellerId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Report either a car or a seller");
        }
        String description = StringUtils.hasText(request.getDescription()) ? request.getDescription().trim() : null;
        if (request.getReason() == ReportReason.OTHER && description == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Describe what is wrong");
        }

        Car car = null;
        String customerId;
        if (aboutCar) {
            car = carRepository.findById(request.getCarId())
                    .orElseThrow(() -> new NotFoundException("Car with the id: " + request.getCarId() + " not found"));
            customerId = car.getCustomer().getId();
        } else {
            customerId = request.getSellerId();
            if (!customerRepository.existsById(customerId)) {
                throw new NotFoundException("Customer with the id: " + customerId + " not found");
            }
        }
        // A blocked seller's cars and page are hidden from everyone but admins, as if they didn't exist
        if (!securityContext.isAdmin() && accountRepository.existsByCustomerIdAndBlockedTrue(customerId)) {
            throw aboutCar
                    ? new NotFoundException("Car with the id: " + request.getCarId() + " not found")
                    : new NotFoundException("Customer with the id: " + customerId + " not found");
        }
        Account reported = accountRepository.findByCustomerId(customerId)
                .orElseThrow(() -> new NotFoundException("Customer with the id: " + customerId + " not found"));
        String reporterId = securityContext.getPrincipal().getAccountId();
        if (reported.getId().equals(reporterId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can't report yourself");
        }
        boolean alreadyReported = aboutCar
                ? reportRepository.existsByReporterIdAndReportedAccountIdAndCarIdAndStatus(
                reporterId, reported.getId(), car.getId(), ReportStatus.OPEN)
                : reportRepository.existsByReporterIdAndReportedAccountIdAndCarIsNullAndStatus(
                reporterId, reported.getId(), ReportStatus.OPEN);
        if (alreadyReported) {
            throw new ConflictException("You have already reported this");
        }

        Report report = new Report();
        report.setReporter(accountRepository.getReferenceById(reporterId));
        report.setReportedAccount(reported);
        report.setCar(car);
        if (car != null) {
            report.setCarTitle(car.getYear() + " " + car.getBrand() + " " + car.getModel());
        }
        report.setReason(request.getReason());
        report.setDescription(description);
        reportRepository.save(report);

        log.info("account {} reported account {} ({}){}", reporterId, reported.getId(), request.getReason(),
                car != null ? " about car " + car.getId() : "");
        return new ReportResponse(report.getId(), report.getStatus(), report.getCreatedAt());
    }
}
