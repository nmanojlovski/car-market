package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.EmailToken;
import com.manojlovski.carmarket.model.enums.EmailTokenPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EmailTokenRepository extends JpaRepository<EmailToken, String> {

    Optional<EmailToken> findByTokenHash(String tokenHash);

    // The account's links, oldest first
    List<EmailToken> findAllByAccountIdOrderByCreatedAt(String accountId);

    // The newest link of this kind, for the "one email a minute" limit
    Optional<EmailToken> findFirstByAccountIdAndPurposeOrderByCreatedAtDesc(String accountId, EmailTokenPurpose purpose);

    // For the "5 emails a day" limit
    long countByAccountIdAndPurposeAndCreatedAtAfter(String accountId, EmailTokenPurpose purpose, Instant after);

    // Makes the account's unused links of this kind useless, when a newer one is sent or one of them is used
    @Modifying(flushAutomatically = true)
    @Query("""
            update EmailToken t set t.usedAt = :now
            where t.account.id = :accountId and t.purpose = :purpose and t.usedAt is null""")
    int useUpAll(@Param("accountId") String accountId, @Param("purpose") EmailTokenPurpose purpose,
                 @Param("now") Instant now);

    @Modifying
    @Query("delete from EmailToken t where t.createdAt < :before")
    int deleteCreatedBefore(@Param("before") Instant before);
}
