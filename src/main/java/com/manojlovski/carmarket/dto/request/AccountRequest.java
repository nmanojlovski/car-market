package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AccountRequest {

    // Can't contain "@" (checked in AccountServiceImpl, which lets accounts from before that rule keep theirs)
    @NotBlank
    @Size(max = 40)
    private String username;

    // Can't be changed after signing up (checked in AccountServiceImpl). 254 characters is the most an email
    // address can have.
    @NotBlank
    @Email
    @Size(max = 254)
    private String email;

    // BCrypt rejects passwords longer than 72 bytes
    @NotBlank
    @Size(max = 72)
    private String password;

}
