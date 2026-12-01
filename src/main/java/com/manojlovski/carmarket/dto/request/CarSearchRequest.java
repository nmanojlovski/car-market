package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

// Filters for GET /api/cars, all optional and given as query parameters, e.g. /api/cars?brand=Audi&maxPrice=20000
@Getter
@Setter
public class CarSearchRequest {

    // Text to find in the brand, model or description
    private String q;

    private String brand;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    // The currency of minPrice and maxPrice. Cars priced in the other currency are converted for the comparison.
    private Currency priceCurrency = Currency.EUR;

    private Integer minYear;

    private Integer maxYear;

    private Integer maxMileage;

    private FuelType fuelType;

    private Transmission transmission;

    private SellerType sellerType;

    // Cars sold in any of these municipalities; repeat the parameter for several (e.g. all of Skopje)
    private List<Municipality> municipality;

    // Only the cars of this seller (customer id)
    private String sellerId;

    // newest (the default), price-asc, price-desc, year-desc or mileage-asc
    private String sort;
}
