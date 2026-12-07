package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.config.security.ClientIp;
import com.manojlovski.carmarket.config.security.HumanCheck;
import com.manojlovski.carmarket.config.security.RequestLimits;
import com.manojlovski.carmarket.dto.request.AccountRequest;
import com.manojlovski.carmarket.dto.request.ForgotPasswordRequest;
import com.manojlovski.carmarket.dto.request.ResetPasswordRequest;
import com.manojlovski.carmarket.dto.request.VerifyEmailRequest;
import com.manojlovski.carmarket.dto.response.VerifyEmailResponse;
import com.manojlovski.carmarket.service.AccountEmailService;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;
    private final AccountEmailService accountEmailService;
    // Signing up and "forgot password" need no login, so these keep scripts from sending them in bulk
    private final ClientIp clientIp;
    private final RequestLimits requestLimits;
    private final HumanCheck humanCheck;

    @GetMapping("/me")
    public AccountResponse getCurrentAccount() {
        return accountService.getCurrentAccount();
    }

    @GetMapping("/{id}")
    public AccountResponse getAccount(@PathVariable String id) {
        return accountService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse createAccount(@RequestBody @Valid AccountRequest accountRequest, HttpServletRequest request) {
        String ip = clientIp.of(request);
        requestLimits.requireSignupAllowed(ip);
        humanCheck.require(request, ip);
        AccountResponse account = accountService.createAccount(accountRequest);
        requestLimits.countSignup(ip);
        return account;
    }

    // The three below are done from a link in an email, so they need no login (see SecurityPatterns.ACCOUNT)
    @PostMapping("/verify-email")
    public VerifyEmailResponse verifyEmail(@RequestBody @Valid VerifyEmailRequest request) {
        return accountEmailService.verifyEmail(request.getToken());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgotPassword(@RequestBody @Valid ForgotPasswordRequest forgotPasswordRequest,
                               HttpServletRequest request) {
        String ip = clientIp.of(request);
        requestLimits.countForgotPassword(ip);
        humanCheck.require(request, ip);
        accountEmailService.forgotPassword(forgotPasswordRequest.getEmail());
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@RequestBody @Valid ResetPasswordRequest request) {
        accountEmailService.resetPassword(request.getToken(), request.getPassword());
    }

    @PostMapping("/me/resend-verification")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendVerification() {
        accountEmailService.resendVerification();
    }

    @PutMapping("/{id}")
    public AccountResponse updateAccount(@PathVariable String id, @RequestBody @Valid AccountRequest accountRequest) {
        return accountService.updateAccount(id, accountRequest);
    }

    @DeleteMapping("/{id}")
    public void deleteAccount(@PathVariable String id) {
        accountService.deleteAccount(id);
    }

}
