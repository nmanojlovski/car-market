package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.dto.request.CustomerRequest;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import com.manojlovski.carmarket.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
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

    // Logos are loaded from where they are kept (logoUrl in responses), not from here. This address was used
    // before that and is kept for links to it: it sends the browser on to the current logo, so it isn't cached.
    @GetMapping("/{id}/logo")
    public ResponseEntity<Void> getLogo(@PathVariable String id) {
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(customerService.logoUrl(id)))
                .cacheControl(CacheControl.noCache())
                .build();
    }

    @GetMapping
    public List<CustomerResponse> getAllCustomers() {
        return customerService.listCustomers();
    }
}
