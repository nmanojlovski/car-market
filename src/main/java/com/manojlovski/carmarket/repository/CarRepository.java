package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Car;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CarRepository extends JpaRepository<Car, String> {

    long countByCustomerId(String customerId);

    // The car, locked until the transaction ends, so two requests changing its photos at once take turns.
    // Otherwise both could pass the "1 to 10 photos" check on the same count.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Car c where c.id = :id")
    Optional<Car> findByIdForUpdate(@Param("id") String id);

    // Which cars each seller has, with one query rather than loading every seller's cars
    @Query("select c.customer.id as customerId, c.id as id from Car c where c.customer.id in :customerIds order by c.createdAt desc")
    List<CarRef> findRefsByCustomerIds(@Param("customerIds") Collection<String> customerIds);

    interface CarRef {
        String getCustomerId();

        String getId();
    }
}
