package com.manojlovski.carmarket.dto.response;

import com.manojlovski.carmarket.model.enums.Role;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

// One account in the admin list. customerId, sellerName and carCount are for accounts with a seller profile.
@Getter
@Setter
public class AdminAccountResponse {

    private String id;

    private String username;

    private String email;

    private Role role;

    private boolean blocked;

    private boolean emailVerified;

    private String customerId;

    private String sellerName;

    private long carCount;

    private Instant createdAt;
}
