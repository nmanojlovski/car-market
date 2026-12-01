package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {
    Optional<Account> findByUsername(String username);

    Optional<Account> findByEmail(String email);

    List<Account> findAllByEmailIgnoreCase(String email);
}
