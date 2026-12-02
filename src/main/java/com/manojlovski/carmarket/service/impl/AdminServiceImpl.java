package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.AdminSearchRequest;
import com.manojlovski.carmarket.dto.request.CarSearchRequest;
import com.manojlovski.carmarket.dto.response.AdminAccountResponse;
import com.manojlovski.carmarket.dto.response.AdminStatsResponse;
import com.manojlovski.carmarket.dto.response.CarResponse;
import com.manojlovski.carmarket.dto.response.PageResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Car;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.Role;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CarSearchRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.AdminService;
import com.manojlovski.carmarket.service.CarService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

// Every change made here is logged with the admin's username, so there is a record of who removed or blocked what
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final CarRepository carRepository;
    private final CarService carService;
    private final SecurityContext securityContext;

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
    public void deleteCar(String id) {
        Car car = carRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Car with the id: " + id + " not found"));
        String description = car.getYear() + " " + car.getBrand() + " " + car.getModel();
        String seller = car.getCustomer().getName();
        carService.delete(car);
        log.info("admin {} deleted car {} ({}, seller {})", adminName(), id, forLog(description), forLog(seller));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getStats() {
        return new AdminStatsResponse(accountRepository.count(), customerRepository.count(), carRepository.count(),
                accountRepository.countByBlockedTrue());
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
        response.setCustomerId(row.getCustomerId());
        response.setSellerName(row.getSellerName());
        response.setCarCount(row.getCarCount());
        response.setCreatedAt(row.getCreatedAt());
        return response;
    }
}
