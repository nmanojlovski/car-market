package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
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

    private String address;

    private String phone;

    @Column(name = "seller_type", nullable = false)
    @Enumerated(value = EnumType.STRING)
    private SellerType sellerType;

    // Left out of toString/equals/hashCode: each Car points back here, so including it recurses forever
    @OneToMany(mappedBy = "customer", fetch = FetchType.EAGER, cascade = CascadeType.REMOVE)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Car> cars;
}
