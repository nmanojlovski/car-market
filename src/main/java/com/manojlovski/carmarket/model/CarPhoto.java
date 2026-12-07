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

    // Where the photo is kept (see ImageFiles.photoKey), in R2 or the local folder
    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    // Where its small JPEG copy for the car lists is kept (see PhotoThumbnails), or null when the photo itself is
    // small enough, or can't be shrunk, and is used as it is
    @Column(name = "thumbnail_key")
    private String thumbnailKey;

    // Display order; the lowest comes first and is the cover photo on the car's card
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
