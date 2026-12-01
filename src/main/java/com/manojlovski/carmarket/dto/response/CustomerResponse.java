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

    private String name;

    private City city;

    private String phone;

    private SellerType sellerType;

    private List<String> carIds;

    private Instant createdAt;

    private Instant updatedAt;
}
