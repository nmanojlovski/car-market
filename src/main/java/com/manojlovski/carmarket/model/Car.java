package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
import com.manojlovski.carmarket.model.enums.Currency;
import com.manojlovski.carmarket.model.enums.FuelType;
import com.manojlovski.carmarket.model.enums.Municipality;
import com.manojlovski.carmarket.model.enums.Transmission;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@EntityListeners(AuditingEntityListener.class)
@Data
@Entity
@Table(name = "car")
public class Car extends BaseModel {

    @Column(nullable = false)
    private String brand;

    @Column(nullable = false)
    private String model;

    @Column(nullable = false)
    private String color;

    @Column(nullable = false)
    private Integer year;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Currency currency;

    // The details below are required when listing a car through the API, but cars listed before
    // they existed don't have them, so the columns allow empty values.

    // Kilometres driven
    private Integer mileage;

    @Column(name = "fuel_type")
    @Enumerated(EnumType.STRING)
    private FuelType fuelType;

    @Enumerated(EnumType.STRING)
    private Transmission transmission;

    // Engine size in cm³ (optional; electric cars have none)
    @Column(name = "engine_size")
    private Integer engineSize;

    // Horsepower (optional)
    private Integer power;

    @Column(length = 2000)
    private String description;

    // Where the car is being sold
    @Enumerated(EnumType.STRING)
    private Municipality municipality;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    // Only admins set these two (PUT /api/admin/cars/{id}/promotion); the seller's own changes keep them.
    // Highlighted: the card is orange.
    @Column(nullable = false)
    private boolean highlighted;

    // Sponsored: moved up in the public search (CarSearchRepository) and marked as sponsored on its card
    @Column(nullable = false)
    private boolean sponsored;
}
