package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@Setter
@EntityListeners(AuditingEntityListener.class)
@Entity
@Table(name = "car_photo")
public class CarPhoto extends BaseModel {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "car_id", nullable = false)
    private Car car;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    // The image itself. Keeping it in the database means photos need no separate file storage and are
    // backed up with everything else.
    @Column(nullable = false)
    private byte[] data;

    // Display order; the lowest comes first and is the cover photo on the car's card
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
