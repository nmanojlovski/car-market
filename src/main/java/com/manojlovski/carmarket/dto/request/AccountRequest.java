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

    @NotBlank
    @Email
    @Size(max = 40)
    private String email;

    // BCrypt rejects passwords longer than 72 bytes
    @NotBlank
    @Size(max = 72)
    private String password;

}
