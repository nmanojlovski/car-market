package com.manojlovski.carmarket.service;

import com.manojlovski.carmarket.dto.response.VerifyEmailResponse;
import com.manojlovski.carmarket.model.Account;

// Confirming the email, and choosing a new password, with links sent by email
public interface AccountEmailService {

    // Sends a new "confirm your email" link (used when signing up)
    void sendVerification(Account account);

    VerifyEmailResponse verifyEmail(String token);

    // For the logged-in user
    void resendVerification();

    // Says nothing about whether the email belongs to an account
    void forgotPassword(String email);

    void resetPassword(String token, String password);
}
