package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {
    Optional<Account> findByUsername(String username);

    Optional<Account> findByEmail(String email);

    List<Account> findAllByEmailIgnoreCase(String email);

    Optional<Account> findByCustomerId(String customerId);

    // Whether the account owning this seller profile is blocked, which hides the profile and its cars
    boolean existsByCustomerIdAndBlockedTrue(String customerId);

    @Query("select a.customer.id from Account a where a.blocked = true and a.customer is not null")
    List<String> findBlockedCustomerIds();

    long countByBlockedTrue();

    // Accounts for the admin page, newest first, with their seller name and number of cars. pattern is a
    // lower-case LIKE pattern matched against the username, email and seller name ("%" for everyone).
    @Query(value = """
            select a.id as id, a.username as username, a.email as email, a.role as role, a.blocked as blocked,
                   c.id as customerId, c.name as sellerName, a.createdAt as createdAt,
                   (select count(car) from Car car where car.customer = c) as carCount
            from Account a left join a.customer c
            where lower(a.username) like :pattern escape '\\'
               or lower(a.email) like :pattern escape '\\'
               or lower(c.name) like :pattern escape '\\'
            order by a.createdAt desc, a.id
            """, countQuery = """
            select count(a)
            from Account a left join a.customer c
            where lower(a.username) like :pattern escape '\\'
               or lower(a.email) like :pattern escape '\\'
               or lower(c.name) like :pattern escape '\\'
            """)
    Page<AdminAccountRow> searchForAdmin(@Param("pattern") String pattern, Pageable pageable);

    interface AdminAccountRow {
        String getId();

        String getUsername();

        String getEmail();

        Role getRole();

        boolean getBlocked();

        String getCustomerId();

        String getSellerName();

        Instant getCreatedAt();

        long getCarCount();
    }
}
