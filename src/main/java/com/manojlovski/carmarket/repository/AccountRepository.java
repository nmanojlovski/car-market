package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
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

    // The account, locked until the transaction ends, so two requests at once can't both pass the
    // "one email a minute" check
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") String id);

    // The account an emailed link belongs to, locked the same way, so two requests with one link can't both
    // use it. The account is locked rather than the link, in the same order as when sending a link.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = (select t.account.id from EmailToken t where t.tokenHash = :tokenHash)")
    Optional<Account> findByEmailTokenForUpdate(@Param("tokenHash") String tokenHash);

    // Accounts whose email wasn't confirmed in time. Admins and accounts with a seller profile are never
    // deleted this way. Their email links go with them (ON DELETE CASCADE); reports they made stay.
    @Modifying
    @Query("""
            delete from Account a
            where a.emailVerified = false and a.createdAt < :before and a.role <> :keep and a.customer is null""")
    int deleteUnverifiedCreatedBefore(@Param("before") Instant before, @Param("keep") Role keep);

    // Whether the account owning this seller profile is blocked, which hides the profile and its cars
    boolean existsByCustomerIdAndBlockedTrue(String customerId);

    @Query("select a.customer.id from Account a where a.blocked = true and a.customer is not null")
    List<String> findBlockedCustomerIds();

    long countByBlockedTrue();

    // Accounts for the admin page, newest first, with their seller name and number of cars. pattern is a
    // lower-case LIKE pattern matched against the username, email and seller name ("%" for everyone).
    @Query(value = """
            select a.id as id, a.username as username, a.email as email, a.role as role, a.blocked as blocked,
                   a.emailVerified as emailVerified,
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

        boolean getEmailVerified();

        String getCustomerId();

        String getSellerName();

        Instant getCreatedAt();

        long getCarCount();
    }
}
