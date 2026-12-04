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

    Logo getLogo(String id);

    // A logo's picture and the address it is served at now (logoUrl), whose ?v= changes with every new logo
    record Logo(byte[] data, String contentType, String url) {
    }
}
