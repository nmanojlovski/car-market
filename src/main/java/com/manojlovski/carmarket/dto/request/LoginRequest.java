package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {

    // The username or the email
    @NotBlank
    @Size(max = 254)
    private String login;

    @NotBlank
    @Size(max = 200)
    private String password;

    // Stay logged in for 30 days, also after the browser closes (see LoginTokens)
    private boolean remember;
}
