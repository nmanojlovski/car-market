package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.City;
import com.manojlovski.carmarket.model.enums.SellerType;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
public class CustomerResponse {

    private String id;
    // The words in the seller's page address, such as "auto-plus": the page is at /sellers/{slug}-{id}
    private String slug;

    private String name;

    private City city;

    private String phone;

    private SellerType sellerType;

    // The seller's spot on the map; both null when they haven't set one
    private Double latitude;

    private Double longitude;

    // Where the company's logo is served (an address on this site), or null without one
    private String logoUrl;

    private List<String> carIds;

    private Instant createdAt;

    private Instant updatedAt;
}
