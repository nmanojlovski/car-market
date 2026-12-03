package com.manojlovski.carmarket.service.impl;

import com.manojlovski.carmarket.config.exception.ConflictException;
import com.manojlovski.carmarket.config.exception.NotFoundException;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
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
    public static final String LINK_USED = "This link has already been used";
    public static final String LINK_EXPIRED = "This link has expired";

    private final AccountRepository accountRepository;
    private final EmailTokenRepository emailTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityContext securityContext;
    private final ApplicationEventPublisher events;

    @Override
    @Transactional
    public void sendVerification(Account account) {
        String token = issueToken(account, VERIFY_EMAIL);
        send(EmailEvent.Kind.VERIFY_EMAIL, account, token);
    }

    @Override
    @Transactional
    public VerifyEmailResponse verifyEmail(String token) {
        EmailToken link = usableLink(token, VERIFY_EMAIL);
        Account account = link.getAccount();
        Instant now = Instant.now();
        link.setUsedAt(now);
        if (account.isEmailVerified()) {
            return new VerifyEmailResponse(true);
        }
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
        EmailToken link = usableLink(token, RESET_PASSWORD);
        Account account = link.getAccount();
        Instant now = Instant.now();
        link.setUsedAt(now);
        emailTokenRepository.useUpAll(account.getId(), RESET_PASSWORD, now);
        account.setPassword(passwordEncoder.encode(password));
        // The link reached the inbox, which is all that confirming the email proves
        account.setEmailVerified(true);
        log.info("account {} chose a new password with an emailed link", account.getId());
        send(EmailEvent.Kind.PASSWORD_CHANGED, account, null);
    }

    // A link that exists, is for this, and hasn't been used or expired; 400 saying which it is otherwise
    private EmailToken usableLink(String token, EmailTokenPurpose purpose) {
        EmailToken link = emailTokenRepository.findByTokenHash(EmailTokens.hash(token))
                .filter(found -> found.getPurpose() == purpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_INVALID));
        if (link.getUsedAt() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_USED);
        }
        if (!link.getExpiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, LINK_EXPIRED);
        }
        return link;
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
        link.setExpiresAt(now.plus(purpose.validFor()));
        emailTokenRepository.save(link);
        return token;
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
