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

    private Instant createdAt;

    private Instant updatedAt;
}
