package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.ForbiddenException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.LoginTokens;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.config.validation.PasswordRules;
import com.manojlovski.carmarket.dto.request.AccountRequest;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.Customer;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.CustomerRepository;
import com.manojlovski.carmarket.service.AccountEmailService;
import com.manojlovski.carmarket.service.AccountService;
import com.manojlovski.carmarket.service.CarPhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    // The web page looks for these
    // The version of the Terms of Use and the Privacy Policy people agree to when signing up. Change it (to the
    // date of the change) whenever the texts in frontend/src/legalTexts.js change in a way that matters.
    public static final String TERMS_VERSION = "2026-12-04-draft";
    public static final String TERMS_NOT_ACCEPTED = "Accept the Terms of Use and the Privacy Policy to sign up";
    public static final String EMAIL_CANNOT_CHANGE = "Your email can't be changed";
    public static final String CURRENT_PASSWORD_WRONG = "Your current password is wrong";
    public static final String EMAIL_AWAITS_CONFIRMATION = "This email is waiting to be confirmed. If it's yours, check "
            + "your inbox or use forgot password.";

    private final AccountRepository accountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContext securityContext;
    private final AccountEmailService accountEmailService;
    private final LoginTokens loginTokens;
    private final CarPhotoService carPhotoService;

    @Override
    public AccountResponse getCurrentAccount() {
        return mapToAccountResponse(findAccount(securityContext.getPrincipal().getAccountId()));
    }

    @Override
    public AccountResponse findById(String id) {
        requireOwnAccount(id);
        return mapToAccountResponse(findAccount(id));
    }

    @Override
    @Transactional
    public AccountResponse createAccount(AccountRequest accountRequest) {
        if (!Boolean.TRUE.equals(accountRequest.getTermsAccepted())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, TERMS_NOT_ACCEPTED);
        }
        requireNoAtSign(accountRequest.getUsername());
        requireUniqueUsername(accountRequest.getUsername(), null);
        String email = normalizeEmail(accountRequest.getEmail());
        requireUnusedEmail(email);
        PasswordRules.requireStrong(accountRequest.getPassword());

        Account account = new Account();
        account.setUsername(accountRequest.getUsername());
        account.setPassword(passwordEncoder.encode(accountRequest.getPassword()));
        account.setEmail(email);
        account.setTermsAcceptedAt(Instant.now());
        account.setTermsVersion(TERMS_VERSION);
        accountRepository.save(account);
        // Logged in straight away, but unconfirmed until the link in this email is opened
        accountEmailService.sendVerification(account);

        return mapToAccountResponse(account);
    }

    @Override
    @Transactional
    public AccountResponse updateAccount(String id, AccountRequest accountRequest) {
        requireOwnAccount(id);
        Account account = findAccount(id);
        // An account made before usernames had to be free of "@" may keep its name, but not pick a new one with it
        if (!accountRequest.getUsername().equals(account.getUsername())) {
            requireNoAtSign(accountRequest.getUsername());
        }
        requireUniqueUsername(accountRequest.getUsername(), id);
        // The email stays as it was confirmed. Otherwise someone could confirm a real address and then swap it
        // for any other. The page sends it back unchanged.
        if (!normalizeEmail(accountRequest.getEmail()).equals(normalizeEmail(account.getEmail()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EMAIL_CANNOT_CHANGE);
        }

        // Asked for every change, so someone at a computer left logged in can't take the account over
        if (accountRequest.getCurrentPassword() == null
                || !passwordEncoder.matches(accountRequest.getCurrentPassword(), account.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, CURRENT_PASSWORD_WRONG);
        }
        // The settings page sends the current password to keep it, which may be from before the rules
        boolean newPassword = !passwordEncoder.matches(accountRequest.getPassword(), account.getPassword());
        if (newPassword) {
            PasswordRules.requireStrong(accountRequest.getPassword());
        }

        account.setUsername(accountRequest.getUsername());
        account.setPassword(passwordEncoder.encode(accountRequest.getPassword()));
        accountRepository.save(account);
        // Anyone logged in elsewhere with the old password is logged out; this browser stays logged in
        if (newPassword) {
            loginTokens.endOthers(id);
        }

        return mapToAccountResponse(account);
    }

    @Override
    @Transactional
    public void deleteAccount(String id) {
        requireOwnAccount(id);
        Account account = findAccount(id);
        Customer customer = account.getCustomer();

        accountRepository.delete(account);
        // The customer profile and its cars belong to this account, so they go with it
        if (customer != null) {
            carPhotoService.deleteFilesOfSeller(customer);
            customerRepository.delete(customer);
        }
    }

    private Account findAccount(String id) {
        return accountRepository.findById(id).orElseThrow(
                () -> new NotFoundException("Account with the id: " + id + " not found")
        );
    }

    private void requireOwnAccount(String id) {
        if (!id.equals(securityContext.getPrincipal().getAccountId())) {
            throw new ForbiddenException("You can only access your own account");
        }
    }

    // So that a username can never be mistaken for an email when logging in
    private static void requireNoAtSign(String username) {
        if (username.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username must not contain @");
        }
    }

    // accountId is the account being updated, or null when creating a new one
    private void requireUniqueUsername(String username, String accountId) {
        accountRepository.findByUsername(username)
                .filter(other -> !other.getId().equals(accountId))
                .ifPresent(other -> {
                    throw new ConflictException("Username " + username + " is already taken");
                });
    }

    // Compared ignoring case (old accounts may still have capitals). An unconfirmed account holding the email is
    // deleted 2 hours after signing up, so its owner is told to look for the email or choose a new password.
    private void requireUnusedEmail(String email) {
        accountRepository.findAllByEmailIgnoreCase(email).stream().findFirst().ifPresent(other -> {
            throw new ConflictException(other.isEmailVerified() ? "Email " + email + " is already in use" : EMAIL_AWAITS_CONFIRMATION);
        });
    }

    // Emails are kept in lower case, so Ana@Gmail.com and ana@gmail.com are one account
    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private AccountResponse mapToAccountResponse(Account account) {
        AccountResponse accountResponse = new AccountResponse();
        accountResponse.setId(account.getId());
        accountResponse.setUsername(account.getUsername());
        accountResponse.setEmail(account.getEmail());
        accountResponse.setRole(account.getRole());
        accountResponse.setEmailVerified(account.isEmailVerified());

        if (account.getCustomer() != null) {
            accountResponse.setCustomerId(account.getCustomer().getId());
        }

        accountResponse.setCreatedAt(account.getCreatedAt());
        accountResponse.setUpdatedAt(account.getUpdatedAt());

        return accountResponse;
    }

}
