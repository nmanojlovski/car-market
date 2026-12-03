package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.enums.EmailTokenPurpose;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;

// One link sent by email: to confirm the email or to choose a new password. The link carries a random token;
// only its SHA-256 hash is kept here (see EmailTokens). It works once, until expiresAt.
@Getter
@Setter
@Entity
@Table(name = "email_token")
public class EmailToken {

    @Id
    @UuidGenerator
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private EmailTokenPurpose purpose;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    // When the link was used, or made useless by a newer link for the same thing
    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
