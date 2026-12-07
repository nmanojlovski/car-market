package com.manojlovski.carmarket.dto.request;

import jakarta.validation.constraints.Email;
import com.manojlovski.carmarket.config.validation.MaxBytes;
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

    // BCrypt rejects passwords longer than 72 bytes, and a Cyrillic letter takes 2
    @NotBlank
    @MaxBytes(value = 72, message = "is too long: at most 72 Latin or 36 Cyrillic letters")
    private String password;

    // Needed when changing the account (PUT): the password it has now, checked in AccountServiceImpl. Not used
    // when signing up.
    private String currentPassword;

    // Only needed when signing up (checked in AccountServiceImpl): agreement to the Terms of Use and the Privacy
    // Policy. Ignored when updating an account.
    private Boolean termsAccepted;

}
