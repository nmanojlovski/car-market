package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.Currency;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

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

    private String customerId;

    private Instant createdAt;

    private Instant updatedAt;

}
