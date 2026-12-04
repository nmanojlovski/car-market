package com.manojlovski.carmarket.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

// A company's logo, at most one per seller profile, with the profile's id as its own
@Getter
@Setter
@Entity
@Table(name = "customer_logo")
public class CustomerLogo {

    @Id
    @Column(name = "customer_id")
    private String customerId;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(nullable = false)
    private byte[] data;
}
