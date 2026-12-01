package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountRequest {

    // No "@", so that a username can never be mistaken for an email when logging in
    @NotBlank
    @Size(max = 40)
    @Pattern(regexp = "[^@]*", message = "must not contain @")
    private String username;

    @NotBlank
    @Email
    @Size(max = 40)
    private String email;

    // BCrypt rejects passwords longer than 72 bytes
    @NotBlank
    @Size(max = 72)
    private String password;

}
