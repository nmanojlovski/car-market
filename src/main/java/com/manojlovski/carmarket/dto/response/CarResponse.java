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
    // The words in the car's page address, such as "volkswagen-golf-7-2018": the page is at
    // /cars/{slug}-{id} (or /cars/{id} when the slug is empty)
    private String slug;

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

    // In display order, the first being the cover photo: each with where browsers load it and its small version
    private List<CarPhotoResponse> photos;

    // The same photos' ids, in the same order
    private List<String> photoIds;

    private String customerId;

    // Enough of the seller to show on a car card. Their phone and city are on their own page.
    private String sellerName;
    // The words in the seller's page address: /sellers/{sellerSlug}-{customerId}
    private String sellerSlug;

    private SellerType sellerType;

    // Where the seller's company logo is served, or null without one
    private String sellerLogoUrl;

    // Whether the seller is blocked, so the car is hidden from everyone but admins. Only admins ever see
    // such cars, so for everyone else this is always false.
    private boolean sellerBlocked;

    // The card is orange
    private boolean highlighted;

    // A priority listing: on the home page and in the first of every ten places in searches, marked on the card
    private boolean sponsored;

    // When each of the two ends; null while it is off, or when an admin turned it on for good
    private Instant highlightedUntil;

    private Instant sponsoredUntil;

    private Instant createdAt;

    private Instant updatedAt;

}
