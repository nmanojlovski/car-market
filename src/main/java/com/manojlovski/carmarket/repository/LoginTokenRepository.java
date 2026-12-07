package com.manojlovski.carmarket.repository;

import com.manojlovski.carmarket.model.LoginToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface LoginTokenRepository extends JpaRepository<LoginToken, String> {

    // With its account, which every request logged in this way needs
    @EntityGraph(attributePaths = "account")
    Optional<LoginToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from LoginToken t where t.tokenHash = :tokenHash")
    int deleteByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("delete from LoginToken t where t.account.id = :accountId")
    int deleteAllOfAccount(@Param("accountId") String accountId);

    @Modifying
    @Query("delete from LoginToken t where t.account.id = :accountId and t.id <> :keepId")
    int deleteAllOfAccountBut(@Param("accountId") String accountId, @Param("keepId") String keepId);

    @Modifying
    @Query("delete from LoginToken t where t.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
