package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.images.ImageFiles;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.SellerType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SellerLogos {

    private final ImageFiles imageFiles;

    // Where browsers load a company's logo from (R2, or the local folder), or null without one. Every new logo
    // gets a key of its own, so browsers may keep each one cached for good.
    public String url(Customer customer) {
        if (customer.getLogoKey() == null || customer.getSellerType() != SellerType.COMPANY) {
            return null;
        }
        return imageFiles.url(customer.getLogoKey());
    }
}
