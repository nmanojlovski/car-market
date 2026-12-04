package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Customer;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, String> {

    // For changing a profile or its logo: a second change waits until the first is saved. Saving writes every
    // column, so otherwise a logo upload and a profile save at once could undo each other's seller type or logo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Customer c where c.id = :id")
    Optional<Customer> findByIdForUpdate(@Param("id") String id);
}
