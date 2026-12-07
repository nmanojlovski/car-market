package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
import com.manojlovski.carmarket.model.enums.City;
import com.manojlovski.carmarket.model.enums.SellerType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@EntityListeners(AuditingEntityListener.class)
@Data
@Entity
@Table(name = "customer")
public class Customer extends BaseModel {

    @Column(nullable = false)
    private String name;

    @Enumerated(value = EnumType.STRING)
    private City city;

    private String phone;

    // Optional spot on the map, public on the seller's page. Both set or both null (see CustomerRequest).
    private Double latitude;

    private Double longitude;

    @Column(name = "seller_type", nullable = false)
    @Enumerated(value = EnumType.STRING)
    private SellerType sellerType;

    // Where the company's logo is kept (see ImageFiles.logoKey), or null without one. Each new logo gets a key of
    // its own, so browsers may keep each one cached for good.
    @Column(name = "logo_key")
    private String logoKey;

    // Left out of toString/equals/hashCode: each Car points back here, so including it recurses forever.
    // Loaded only when used: otherwise every login and every car search would load all of a seller's cars.
    @OneToMany(mappedBy = "customer", fetch = FetchType.LAZY, cascade = CascadeType.REMOVE)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Car> cars;
}
