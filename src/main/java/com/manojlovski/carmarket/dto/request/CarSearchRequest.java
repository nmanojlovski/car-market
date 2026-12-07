package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.SellerType;
import com.manojlovski.carmarket.model.enums.Transmission;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

// Filters for GET /api/cars, all optional and given as query parameters, e.g. /api/cars?brand=Audi&maxPrice=20000
@Getter
@Setter
public class CarSearchRequest {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 50;

    // Which page of results, counting from 0
    @Min(0)
    private int page = 0;

    // Cars per page: 20 unless asked, and never more than 50, so nobody can download every car at once
    @Min(1)
    private int size = DEFAULT_PAGE_SIZE;

    // Text to find in the brand, model or description
    private String q;

    private String brand;

    // In English, as cars store it (e.g. Grey), in any letter case
    private String color;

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

    // Only priority cars, in a random order (the home page)
    private boolean priority;

    // Sets the random order of the priority cars, so it stays the same while a visitor pages through (the web page
    // sends one of its own per browser tab). Without it the order changes every 10 minutes.
    private Long seed;

    public int pageSize() {
        return Math.min(size, MAX_PAGE_SIZE);
    }
}
