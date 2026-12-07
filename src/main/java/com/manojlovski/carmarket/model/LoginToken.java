package com.manojlovski.carmarket.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.time.Instant;

// One browser that is logged in. The browser keeps a random token in a cookie; only its SHA-256 hash is kept here
// (see LoginTokens). It works until expiresAt, which moves on while the browser keeps using it.
@Getter
@Setter
@Entity
@Table(name = "login_token")
public class LoginToken {

    @Id
    @UuidGenerator
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    // "Remember me" was ticked: the login lasts 30 days instead of only while the browser stays open
    @Column(nullable = false)
    private boolean remember;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_used_at", nullable = false)
    private Instant lastUsedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
