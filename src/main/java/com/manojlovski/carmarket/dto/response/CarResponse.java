package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Setter
@Getter
public class CarResponse {

    private String id;

    private String brand;

    private String model;

    private int year;

    private String color;

    private BigDecimal price;

    private Currency currency;

    private Integer mileage;

    private FuelType fuelType;

    private Transmission transmission;

    private Integer engineSize;

    private Integer power;

    private String description;

    private Municipality municipality;

    // In display order; each one is served at /api/photos/{id}, and the first is the cover photo
    private List<String> photoIds;

    private String customerId;

    // Enough of the seller to show on a car card. Their phone and city are on their own page.
    private String sellerName;

    private SellerType sellerType;

    private Instant createdAt;

    private Instant updatedAt;

}
