package com.manojlovski.carmarket.dto.request;

import com.manojlovski.carmarket.config.validation.MaxBytes;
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

    // BCrypt rejects passwords longer than 72 bytes, and a Cyrillic letter takes 2
    @NotBlank
    @MaxBytes(value = 72, message = "is too long: at most 72 Latin or 36 Cyrillic letters")
    private String password;
}
