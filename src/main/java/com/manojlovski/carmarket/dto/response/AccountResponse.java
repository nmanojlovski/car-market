package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class AccountResponse {

    private String id;

    private String username;

    private String email;

    private String customerId;

    private Role role;

    // False until the email is confirmed; such accounts are deleted 2 hours after createdAt
    private boolean emailVerified;

    private Instant createdAt;

    private Instant updatedAt;
}
