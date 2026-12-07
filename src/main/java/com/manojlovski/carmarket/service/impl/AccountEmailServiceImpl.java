package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.LoginTokens;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.config.validation.PasswordRules;
import com.manojlovski.carmarket.dto.response.VerifyEmailResponse;
import com.manojlovski.carmarket.email.EmailEvent;
import com.manojlovski.carmarket.email.EmailTokens;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.EmailToken;
import com.manojlovski.carmarket.model.enums.EmailTokenPurpose;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.EmailTokenRepository;
import com.manojlovski.carmarket.service.AccountEmailService;
import com.manojlovski.carmarket.web.PageTexts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static com.manojlovski.carmarket.model.enums.EmailTokenPurpose.RESET_PASSWORD;
import static com.manojlovski.carmarket.model.enums.EmailTokenPurpose.VERIFY_EMAIL;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountEmailServiceImpl implements AccountEmailService {

    // At most one email a minute and 5 a day of each kind, for each account, so nobody can flood an inbox
    static final Duration WAIT_BETWEEN_EMAILS = Duration.ofMinutes(1);
    static final int EMAILS_PER_DAY = 5;

    // The web page looks for these to explain what to do next
    public static final String LINK_INVALID = "This link is not valid";
    // A link replaced by a newer one is marked used too, so this message covers both
    public static final String LINK_USED = "This link has already been used, or a newer one was sent";
    public static final String LINK_EXPIRED = "This link has expired";
    public static final String CONFIRM_TIME_UP = "The time to confirm this email is up";

    private final AccountRepository accountRepository;
    private final EmailTokenRepository emailTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContext securityContext;
    private final ApplicationEventPublisher events;
    private final LoginTokens loginTokens;

    @Override
    @Transactional
    public void sendVerification(Account account) {
        String token = issueToken(account, VERIFY_EMAIL);
        send(EmailEvent.Kind.VERIFY_EMAIL, account, token);
    }

    @Override
    @Transactional
    public VerifyEmailResponse verifyEmail(String token) {
        EmailToken link = findLink(token, VERIFY_EMAIL);
        Account account = link.getAccount();
        // Opening the link again once the email is confirmed (with it, or by choosing a new password) isn't a
        // mistake, even though the link itself is used up or expired by then
        if (account.isEmailVerified()) {
            return new VerifyEmailResponse(true);
        }
        requireUsable(link);
        Instant now = Instant.now();
        link.setUsedAt(now);
        account.setEmailVerified(true);
        emailTokenRepository.useUpAll(account.getId(), VERIFY_EMAIL, now);
        log.info("account {} confirmed its email", account.getId());
        return new VerifyEmailResponse(false);
    }

    @Override
    @Transactional
    public void resendVerification() {
        Account account = lockAccount(securityContext.getPrincipal().getAccountId());
        if (account.isEmailVerified()) {
            throw new ConflictException("Your email is already confirmed");
        }
        // The account is about to be deleted, and a new link would end with it
        if (!Instant.now().isBefore(confirmDeadline(account))) {
            throw new ConflictException(CONFIRM_TIME_UP);
        }
        requireAllowed(account, VERIFY_EMAIL);
        sendVerification(account);
    }

    // The answer is the same whether or not the email belongs to an account, so this can't be used to find out
    // who has signed up. Blocked accounts get nothing, and neither do accounts over the limit (silently).
    @Override
    @Transactional
    public void forgotPassword(String email) {
        Optional<Account> found = findByEmail(email).filter(account -> !account.isBlocked());
        if (found.isEmpty()) {
            return;
        }
        Account account = lockAccount(found.get().getId());
        if (whyNotAllowed(account, RESET_PASSWORD) != null) {
            log.info("no new password email for account {}: too many asked for", account.getId());
            return;
        }
        String token = issueToken(account, RESET_PASSWORD);
        send(EmailEvent.Kind.RESET_PASSWORD, account, token);
    }

    @Override
    @Transactional
    public void resetPassword(String token, String password) {
        EmailToken link = findLink(token, RESET_PASSWORD);
        requireUsable(link);
        // After the link, so a dead link is reported before the password. Nothing is changed yet.
        PasswordRules.requireStrong(password);
        Account account = link.getAccount();
        Instant now = Instant.now();
        link.setUsedAt(now);
        emailTokenRepository.useUpAll(account.getId(), RESET_PASSWORD, now);
        account.setPassword(passwordEncoder.encode(password));
        // Whoever knew the old password is logged out everywhere; the owner logs in with the new one
        loginTokens.endAll(account.getId());
        // The link reached the inbox, which is all that confirming the email proves
        account.setEmailVerified(true);
        log.info("account {} chose a new password with an emailed link", account.getId());
        send(EmailEvent.Kind.PASSWORD_CHANGED, account, null);
    }

    // The link with this token, for this; 400 if there is none. Its account is locked first, until the transaction
    // ends, so the link is read only once no other request is using or replacing it.
    private EmailToken findLink(String token, EmailTokenPurpose purpose) {
        String hash = EmailTokens.hash(token);
        accountRepository.findByEmailTokenForUpdate(hash);
        return emailTokenRepository.findByTokenHash(hash)
                .filter(found -> found.getPurpose() == purpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_INVALID));
    }

    // 400 saying so if the link has been used or has expired
    private static void requireUsable(EmailToken link) {
        if (link.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_USED);
        }
        if (!link.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_EXPIRED);
        }
    }

    // A new link replaces the account's earlier unused ones for the same thing. Returns the token for the link;
    // only its hash is saved.
    private String issueToken(Account account, EmailTokenPurpose purpose) {
        Instant now = Instant.now();
        emailTokenRepository.useUpAll(account.getId(), purpose, now);
        String token = EmailTokens.newToken();
        EmailToken link = new EmailToken();
        link.setAccount(account);
        link.setPurpose(purpose);
        link.setTokenHash(EmailTokens.hash(token));
        link.setCreatedAt(now);
        Instant expiresAt = now.plus(purpose.validFor());
        // A link to confirm the email ends with the account, however late it was sent
        if (purpose == VERIFY_EMAIL && account.getCreatedAt() != null && confirmDeadline(account).isBefore(expiresAt)) {
            expiresAt = confirmDeadline(account);
        }
        link.setExpiresAt(expiresAt);
        emailTokenRepository.save(link);
        return token;
    }

    // When an unconfirmed account is deleted (see UnverifiedAccountCleanup)
    private static Instant confirmDeadline(Account account) {
        return account.getCreatedAt().plus(UnverifiedAccountCleanup.KEEP_UNVERIFIED);
    }

    private void requireAllowed(Account account, EmailTokenPurpose purpose) {
        String reason = whyNotAllowed(account, purpose);
        if (reason != null) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, reason);
        }
    }

    // null when another email of this kind may be sent now
    private String whyNotAllowed(Account account, EmailTokenPurpose purpose) {
        Instant now = Instant.now();
        boolean tooSoon = emailTokenRepository.findFirstByAccountIdAndPurposeOrderByCreatedAtDesc(account.getId(), purpose)
                .filter(last -> last.getCreatedAt().isAfter(now.minus(WAIT_BETWEEN_EMAILS)))
                .isPresent();
        if (tooSoon) {
            return "Wait a minute before asking for another email";
        }
        long today = emailTokenRepository.countByAccountIdAndPurposeAndCreatedAtAfter(account.getId(), purpose,
                now.minus(Duration.ofDays(1)));
        return today >= EMAILS_PER_DAY ? "You can get at most " + EMAILS_PER_DAY + " of these emails a day" : null;
    }

    private void send(EmailEvent.Kind kind, Account account, String token) {
        events.publishEvent(new EmailEvent(kind, account.getEmail(), account.getUsername(), token,
                PageTexts.currentLanguage()));
    }

    // Emails are kept in lower case; an old one in other letters is found too, unless that matches two accounts
    private Optional<Account> findByEmail(String email) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        return accountRepository.findByEmail(normalized).or(() -> {
            List<Account> matches = accountRepository.findAllByEmailIgnoreCase(normalized);
            return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
        });
    }

    private Account lockAccount(String id) {
        return accountRepository.findByIdForUpdate(id).orElseThrow(
                () -> new NotFoundException("Account with the id: " + id + " not found"));
    }
}
