package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.request.CustomerRequest;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.model.CustomerLogo;
import com.manojlovski.carmarket.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse createCustomer(@RequestBody @Valid CustomerRequest customerRequest) {
        return customerService.createCustomer(customerRequest);
    }

    @PutMapping("/{id}")
    public CustomerResponse updateCustomer(@PathVariable String id,@RequestBody @Valid CustomerRequest customerRequest) {
        return customerService.updateCustomer(id, customerRequest);
    }

    @DeleteMapping("/{id}")
    public void deleteCustomer(@PathVariable String id) {
        customerService.deleteCustomer(id);
    }

    @GetMapping("/{id}")
    public CustomerResponse getCustomer(@PathVariable String id) {
        return customerService.findById(id);
    }

    // A company's logo, as multipart form data in a part named "file": replaces any earlier one. Answers the profile.
    @PutMapping(path = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CustomerResponse setLogo(@PathVariable String id, @RequestParam("file") MultipartFile file) {
        return customerService.setLogo(id, file);
    }

    @DeleteMapping("/{id}/logo")
    public CustomerResponse deleteLogo(@PathVariable String id) {
        return customerService.deleteLogo(id);
    }

    // Public, like the seller's page. The page asks for it with ?v= and the time it last changed (the logoUrl
    // in responses), so that address may be cached for good; any other address is checked again each time.
    @GetMapping("/{id}/logo")
    public ResponseEntity<byte[]> getLogo(@PathVariable String id, @RequestParam(required = false) Long v) {
        CustomerLogo logo = customerService.getLogo(id);
        String current = customerService.findById(id).getLogoUrl();
        boolean versioned = v != null && current != null && current.endsWith("?v=" + v);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(logo.getContentType()))
                .cacheControl(versioned ? CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable() : CacheControl.noCache())
                .body(logo.getData());
    }

    @GetMapping
    public List<CustomerResponse> getAllCustomers() {
        return customerService.listCustomers();
    }
}
