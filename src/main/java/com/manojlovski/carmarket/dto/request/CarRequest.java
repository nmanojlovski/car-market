package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.Transmission;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CarRequest {

    @NotBlank
    @Size(max = 20)
    private String brand;

    @NotBlank
    @Size(max = 20)
    private String model;

    @NotNull
    @Min(1886)
    @Max(2100)
    private Integer year;

    @NotBlank
    @Size(max = 20)
    private String color;

    @NotNull
    @DecimalMin(value = "0", inclusive = false)
    @Digits(integer = 10, fraction = 2)
    private BigDecimal price;

    @NotNull
    private Currency currency;

    // Kilometres driven
    @NotNull
    @Min(0)
    @Max(2_000_000)
    private Integer mileage;

    @NotNull
    private FuelType fuelType;

    @NotNull
    private Transmission transmission;

    // Engine size in cm³; optional
    @Min(50)
    @Max(10_000)
    private Integer engineSize;

    // Horsepower; optional
    @Min(1)
    @Max(2_000)
    private Integer power;

    @Size(max = 2000)
    private String description;

    // Where the car is being sold
    @NotNull
    private Municipality municipality;
}
