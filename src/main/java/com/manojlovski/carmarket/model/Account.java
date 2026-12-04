package com.manojlovski.carmarket.model;

import com.manojlovski.carmarket.model.base.BaseModel;
import com.manojlovski.carmarket.model.enums.Role;
import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.Instant;

@EqualsAndHashCode(callSuper = true)
@EntityListeners(AuditingEntityListener.class)
@Data
@Entity
@Table(name = "account")
public class Account extends BaseModel {

    @Column(nullable = false, unique = true)
    private String username;

    // Kept in lower case (see AccountServiceImpl), and never changed after signing up: otherwise someone could
    // confirm a real address and then swap it for any other
    @Column(nullable = false, unique = true)
    private String email;

    // False until the owner opens the link sent to their email. Until then they can look around but not sell or
    // report, and the account is deleted 2 hours after signing up (see UnverifiedAccountCleanup).
    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(nullable = false)
    private String password;

    // When this account agreed to the Terms of Use and the Privacy Policy while signing up, and the version of
    // them (see AccountServiceImpl.TERMS_VERSION). Both null for accounts made before the terms existed.
    @Column(name = "terms_accepted_at")
    private Instant termsAcceptedAt;

    @Column(name = "terms_version", length = 20)
    private String termsVersion;

    @OneToOne
    @JoinColumn(name = "customer_id", referencedColumnName = "id")
    private Customer customer;

    // USER for everyone. ADMIN is set by hand in the database; no API changes it.
    @Column(nullable = false)
    @Enumerated(value = EnumType.STRING)
    private Role role = Role.USER;

    // A blocked account can't log in, and its cars and seller page are hidden from everyone but admins.
    // Nothing is deleted, so unblocking brings it all back.
    @Column(nullable = false)
    private boolean blocked;

}
