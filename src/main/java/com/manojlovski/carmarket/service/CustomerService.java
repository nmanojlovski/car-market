package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.request.CustomerRequest;
import com.manojlovski.carmarket.dto.response.CustomerResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface CustomerService {

    CustomerResponse createCustomer(CustomerRequest customerRequest);

    CustomerResponse updateCustomer(String id, CustomerRequest customerRequest);

    CustomerResponse findById(String id);

    void deleteCustomer(String id);

    List<CustomerResponse> listCustomers();

    CustomerResponse setLogo(String id, MultipartFile file);

    CustomerResponse deleteLogo(String id);

    // Where the company's logo is loaded from; 404 without one, or for a blocked seller (except for admins)
    String logoUrl(String id);
}
