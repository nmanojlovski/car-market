package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// The token from the link in the "confirm your email" email
@Getter
@Setter
public class VerifyEmailRequest {

    @NotBlank
    @Size(max = 100)
    private String token;
}
