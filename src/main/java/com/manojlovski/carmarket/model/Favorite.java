package com.manojlovski.carmarket.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;

// A car an account has saved. Rows are added with an INSERT ... ON CONFLICT DO NOTHING in FavoriteRepository
// (saving the same car twice, even at the same moment, is not an error); this entity is for reading them.
@Getter
@Setter
@Entity
@Table(name = "favorite")
public class Favorite {

    @Id
    @UuidGenerator
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
