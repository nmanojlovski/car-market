package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

// The token from the link in the "new password" email, and the new password, with the same rules as when
// signing up
@Getter
@Setter
public class ResetPasswordRequest {

    @NotBlank
    @Size(max = 100)
    private String token;

    // BCrypt rejects passwords longer than 72 bytes
    @NotBlank
    @Size(max = 72)
    private String password;
}
