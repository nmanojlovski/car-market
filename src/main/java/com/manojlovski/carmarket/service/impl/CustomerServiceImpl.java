package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.dto.request.CustomerRequest;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.images.PhotoChecks;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CarRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.CarPhotoService;
import com.manojlovski.carmarket.service.CustomerService;
import com.manojlovski.carmarket.web.SellerLogos;
import com.manojlovski.carmarket.web.Slugs;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    // The web page looks for these
    public static final String ONLY_COMPANIES_HAVE_LOGOS = "Only companies can add a logo";
    public static final int MAX_LOGO_MEGABYTES = 2;
    public static final String LOGO_TOO_LARGE = "The logo can be at most " + MAX_LOGO_MEGABYTES + " MB";

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final CarRepository carRepository;
    private final SecurityContext securityContext;
    private final CarPhotoService carPhotoService;
    private final ImageFiles imageFiles;
    private final SellerLogos sellerLogos;
    private final PhotoChecks photoChecks;

    @Override
    @Transactional
    public CustomerResponse createCustomer(CustomerRequest customerRequest) {
        securityContext.requireVerifiedEmail();
        Account account = findCurrentAccount();
        if (account.getCustomer() != null) {
            throw new ConflictException("Account with the id: " + account.getId() + " already has a customer associated with it.");
        }

        Customer customer = new Customer();
        customer.setName(customerRequest.getName());
        customer.setCity(customerRequest.getCity());
        customer.setPhone(customerRequest.getPhone());
        customer.setSellerType(customerRequest.getSellerType());
        customer.setLatitude(roundLocation(customerRequest.getLatitude()));
        customer.setLongitude(roundLocation(customerRequest.getLongitude()));
        customerRepository.save(customer);

        account.setCustomer(customer);
        accountRepository.save(account);

        return mapToCustomerResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse updateCustomer(String id, CustomerRequest customerRequest) {
        Customer customer = findCustomerForUpdate(id);
        requireOwnCustomer(customer);

        customer.setName(customerRequest.getName());
        customer.setCity(customerRequest.getCity());
        customer.setPhone(customerRequest.getPhone());
        customer.setSellerType(customerRequest.getSellerType());
        customer.setLatitude(roundLocation(customerRequest.getLatitude()));
        customer.setLongitude(roundLocation(customerRequest.getLongitude()));
        // Only companies show a logo, so one that stops being a company loses it
        if (customer.getSellerType() != SellerType.COMPANY) {
            removeLogo(customer);
        }
        customerRepository.save(customer);

        return mapToCustomerResponse(customer);
    }

    // Replaces the company's logo. Checked like car photos: JPEG, PNG or WebP by its first bytes.
    @Override
    @Transactional
    public CustomerResponse setLogo(String id, MultipartFile file) {
        Customer customer = findCustomerForUpdate(id);
        requireOwnCustomer(customer);
        if (customer.getSellerType() != SellerType.COMPANY) {
            throw new ConflictException(ONLY_COMPANIES_HAVE_LOGOS);
        }
        byte[] data = readBytes(file);
        if (data.length > MAX_LOGO_MEGABYTES * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, LOGO_TOO_LARGE);
        }
        String contentType = CarPhotoServiceImpl.detectImageType(data);
        if (contentType == null) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only JPEG, PNG or WebP images are allowed");
        }

        photoChecks.checkLogo(customer, new PhotoChecks.Picture(data, contentType));

        String key = ImageFiles.logoKey(id, contentType);
        imageFiles.store(key, data, contentType);
        imageFiles.deleteAfterCommit(Collections.singletonList(customer.getLogoKey()));
        customer.setLogoKey(key);
        customerRepository.save(customer);
        return mapToCustomerResponse(customer);
    }

    @Override
    @Transactional
    public CustomerResponse deleteLogo(String id) {
        Customer customer = findCustomerForUpdate(id);
        requireOwnCustomer(customer);
        removeLogo(customer);
        customerRepository.save(customer);
        return mapToCustomerResponse(customer);
    }

    // Hidden with the rest of a blocked seller's page, except from admins
    @Override
    @Transactional(readOnly = true)
    public String logoUrl(String id) {
        Customer customer = findCustomer(id);
        boolean hidden = !securityContext.isAdmin() && accountRepository.existsByCustomerIdAndBlockedTrue(id);
        String url = sellerLogos.url(customer);
        if (hidden || url == null) {
            throw new NotFoundException("Logo of the customer with the id: " + id + " not found");
        }
        return url;
    }

    private void removeLogo(Customer customer) {
        if (customer.getLogoKey() != null) {
            imageFiles.deleteAfterCommit(List.of(customer.getLogoKey()));
            customer.setLogoKey(null);
        }
    }

    private static byte[] readBytes(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerResponse findById(String id) {
        Customer customer = findCustomer(id);
        // A blocked seller's page is hidden, as if it didn't exist, from everyone but admins
        if (!securityContext.isAdmin() && accountRepository.existsByCustomerIdAndBlockedTrue(id)) {
            throw new NotFoundException("Customer with the id: " + id + " not found");
        }
        return mapToCustomerResponse(customer);
    }

    @Override
    @Transactional
    public void deleteCustomer(String id) {
        Customer customer = findCustomer(id);
        requireOwnCustomer(customer);

        // Unlink the account so it keeps working without a profile. The customer's cars are
        // deleted with it (cascade on Customer.cars).
        findCurrentAccount().setCustomer(null);
        carPhotoService.deleteFilesOfSeller(customer);
        customerRepository.delete(customer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerResponse> listCustomers() {
        Set<String> hidden = securityContext.isAdmin() ? Set.of() : Set.copyOf(accountRepository.findBlockedCustomerIds());
        return mapToCustomerResponses(customerRepository.findAll().stream()
                .filter(customer -> !hidden.contains(customer.getId()))
                .toList());
    }

    private Customer findCustomer(String id) {
        return customerRepository.findById(id).orElseThrow(
                () -> new NotFoundException("Customer with the id: " + id + " not found")
        );
    }

    private Customer findCustomerForUpdate(String id) {
        return customerRepository.findByIdForUpdate(id).orElseThrow(
                () -> new NotFoundException("Customer with the id: " + id + " not found")
        );
    }

    private Account findCurrentAccount() {
        String accountId = securityContext.getPrincipal().getAccountId();
        return accountRepository.findById(accountId).orElseThrow(
                () -> new NotFoundException("Account with the id: " + accountId + " not found")
        );
    }

    private void requireOwnCustomer(Customer customer) {
        if (!customer.getId().equals(securityContext.getPrincipal().getCustomerId())) {
            throw new ForbiddenException("You can only change your own customer profile");
        }
    }

    // 5 decimals is about a metre: plenty for a pin on a business, and no more precise than a person can place it
    private static Double roundLocation(Double degrees) {
        return degrees == null ? null : Math.round(degrees * 100_000d) / 100_000d;
    }

    private CustomerResponse mapToCustomerResponse(Customer customer) {
        return mapToCustomerResponses(List.of(customer)).getFirst();
    }

    // Looks up the car ids of all the sellers with one query, rather than loading each seller's cars
    private List<CustomerResponse> mapToCustomerResponses(List<Customer> customers) {
        Map<String, List<String>> carIds = new HashMap<>();
        if (!customers.isEmpty()) {
            for (CarRepository.CarRef car : carRepository.findRefsByCustomerIds(customers.stream().map(Customer::getId).toList())) {
                carIds.computeIfAbsent(car.getCustomerId(), customerId -> new ArrayList<>()).add(car.getId());
            }
        }
        return customers.stream()
                .map(customer -> mapToCustomerResponse(customer, carIds.getOrDefault(customer.getId(), List.of())))
                .toList();
    }

    private CustomerResponse mapToCustomerResponse(Customer customer, List<String> carIds) {
        CustomerResponse customerResponse = new CustomerResponse();
        customerResponse.setId(customer.getId());
        customerResponse.setSlug(Slugs.sellerSlug(customer.getName()));
        customerResponse.setName(customer.getName());
        customerResponse.setCity(customer.getCity());
        customerResponse.setPhone(customer.getPhone());
        customerResponse.setSellerType(customer.getSellerType());
        customerResponse.setLatitude(customer.getLatitude());
        customerResponse.setLongitude(customer.getLongitude());
        customerResponse.setLogoUrl(sellerLogos.url(customer));

        customerResponse.setCarIds(carIds);

        customerResponse.setCreatedAt(customer.getCreatedAt());
        customerResponse.setUpdatedAt(customer.getUpdatedAt());

        return customerResponse;
    }
}
