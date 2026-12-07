package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.CarPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CarPhotoRepository extends JpaRepository<CarPhoto, String> {

    // Which photos each car has, in display order, and where their files are
    @Query("select p.car.id as carId, p.id as id, p.storageKey as storageKey, p.thumbnailKey as thumbnailKey"
            + " from CarPhoto p where p.car.id in :carIds order by p.sortOrder, p.createdAt")
    List<PhotoRef> findRefsByCarIds(@Param("carIds") Collection<String> carIds);

    long countByCarId(String carId);

    // Which of these photos belong to the car
    @Query("select p.id from CarPhoto p where p.car.id = :carId and p.id in :photoIds")
    List<String> findIdsOfCar(@Param("carId") String carId, @Param("photoIds") Collection<String> photoIds);

    @Query("select coalesce(max(p.sortOrder), 0) from CarPhoto p where p.car.id = :carId")
    int findLastSortOrder(@Param("carId") String carId);

    // The same for photos picked by id, and for all the photos of a seller's cars. Never the entities: these are
    // read just before the rows are deleted, and a loaded photo would point at a car that is gone.
    @Query("select p.car.id as carId, p.id as id, p.storageKey as storageKey, p.thumbnailKey as thumbnailKey"
            + " from CarPhoto p where p.id in :ids")
    List<PhotoRef> findRefsByIds(@Param("ids") Collection<String> ids);

    @Query("select p.car.id as carId, p.id as id, p.storageKey as storageKey, p.thumbnailKey as thumbnailKey"
            + " from CarPhoto p where p.car.customer.id = :customerId")
    List<PhotoRef> findRefsByCustomerId(@Param("customerId") String customerId);

    interface PhotoRef {
        String getCarId();

        String getId();

        String getStorageKey();

        String getThumbnailKey();
    }
}
