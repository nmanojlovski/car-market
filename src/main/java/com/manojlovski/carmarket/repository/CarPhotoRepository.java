package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.CarPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CarPhotoRepository extends JpaRepository<CarPhoto, String> {

    // Which photos each car has, in display order, without loading the images themselves
    @Query("select p.car.id as carId, p.id as id from CarPhoto p where p.car.id in :carIds order by p.sortOrder, p.createdAt")
    List<PhotoRef> findRefsByCarIds(@Param("carIds") Collection<String> carIds);

    long countByCarId(String carId);

    @Query("select coalesce(max(p.sortOrder), 0) from CarPhoto p where p.car.id = :carId")
    int findLastSortOrder(@Param("carId") String carId);

    interface PhotoRef {
        String getCarId();

        String getId();
    }
}
