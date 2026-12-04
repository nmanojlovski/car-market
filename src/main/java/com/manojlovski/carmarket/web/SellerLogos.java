package com.manojlovski.carmarket.web;

import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.model.enums.SellerType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SellerLogos {

    // Where a company's logo is served, or null without one. The address changes with every new logo, so
    // browsers may keep each one cached for good.
    public static String url(Customer customer) {
        if (customer.getLogoUpdatedAt() == null || customer.getSellerType() != SellerType.COMPANY) {
            return null;
        }
        return "/api/customers/" + customer.getId() + "/logo?v=" + customer.getLogoUpdatedAt().toEpochMilli();
    }
}
