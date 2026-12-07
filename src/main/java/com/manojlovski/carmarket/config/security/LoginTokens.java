package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.config.security.user.CustomUserDetails;
import com.manojlovski.carmarket.email.EmailTokens;
import com.manojlovski.carmarket.model.LoginToken;
import com.manojlovski.carmarket.repository.AccountRepository;
import com.manojlovski.carmarket.repository.LoginTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseCookie;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

// How the web page stays logged in. Logging in (AuthController) gives the browser a random token in a cookie that
// the page's JavaScript can't read; the browser sends it with every API call, and LoginTokenFilter logs the call
// in with it. The database keeps only the token's SHA-256 hash. With "Remember me" a login lasts 30 days from its
// last use, otherwise 12 hours from its last use, and its cookie goes when the browser closes.
// See the README's "Staying logged in".
@Slf4j
@Service
@RequiredArgsConstructor
public class LoginTokens {

    public static final String COOKIE = "car_market_login";
    static final Duration REMEMBERED_FOR = Duration.ofDays(30);
    static final Duration NOT_REMEMBERED_FOR = Duration.ofHours(12);
    // How often a login in use is moved on: an hour, so a busy browser costs one database write an hour, not one
    // a request
    static final Duration RENEW_EVERY = Duration.ofHours(1);

    private final LoginTokenRepository loginTokenRepository;
    private final AccountRepository accountRepository;
    private final CustomUserDetailsService userDetailsService;
    private final Clock clock;

    // A browser logged in with its cookie. renewed: its login was just moved on, so a remembered one gets its
    // cookie again with the new 30 days.
    public record LoggedIn(String tokenId, CustomUserDetails user, boolean remember, boolean renewed) {
    }

    // Put on the Authentication of a request logged in with a cookie, so that endOthers knows which login to keep
    public record Details(String tokenId) {
    }

    // A new login for the account; the token goes into the cookie
    @Transactional
    public String start(String accountId, boolean remember) {
        String token = EmailTokens.newToken();
        Instant now = clock.instant();
        LoginToken login = new LoginToken();
        login.setAccount(accountRepository.getReferenceById(accountId));
        login.setTokenHash(EmailTokens.hash(token));
        login.setRemember(remember);
        login.setCreatedAt(now);
        login.setLastUsedAt(now);
        login.setExpiresAt(now.plus(lifetime(remember)));
        loginTokenRepository.save(login);
        return token;
    }

    // Who this token logs in, if it still works. A blocked account's logins are ended when it is blocked
    // (AdminServiceImpl); one that slips through is refused here as well.
    @Transactional
    public Optional<LoggedIn> use(String token) {
        Instant now = clock.instant();
        Optional<LoginToken> found = loginTokenRepository.findByTokenHash(EmailTokens.hash(token))
                .filter(login -> login.getExpiresAt().isAfter(now));
        if (found.isEmpty()) {
            return Optional.empty();
        }
        LoginToken login = found.get();
        CustomUserDetails user = userDetailsService.loadUserByAccount(login.getAccount());
        if (!user.isEnabled()) {
            return Optional.empty();
        }
        boolean renew = !login.getLastUsedAt().plus(RENEW_EVERY).isAfter(now);
        if (renew) {
            login.setLastUsedAt(now);
            login.setExpiresAt(now.plus(lifetime(login.isRemember())));
        }
        return Optional.of(new LoggedIn(login.getId(), user, login.isRemember(), renew));
    }

    // Logging out on this browser
    @Transactional
    public void end(String token) {
        loginTokenRepository.deleteByTokenHash(EmailTokens.hash(token));
    }

    // Every browser logged in to the account: "log out everywhere", a password chosen by email, being blocked
    @Transactional
    public void endAll(String accountId) {
        loginTokenRepository.deleteAllOfAccount(accountId);
    }

    // Every browser but the one making this request, when the password is changed in the settings: whoever
    // changed it stays logged in, anyone who knew the old one is out. All of them when the request came with
    // HTTP Basic.
    @Transactional
    public void endOthers(String accountId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof Details details) {
            loginTokenRepository.deleteAllOfAccountBut(accountId, details.tokenId());
        } else {
            loginTokenRepository.deleteAllOfAccount(accountId);
        }
    }

    // HttpOnly: the page's JavaScript can't read it, so a script slipped into the page can't carry it off.
    // Secure: only over HTTPS (browsers make an exception for http://localhost). SameSite=Lax: other sites can't
    // make the browser send it along with a form they submit. Only /api needs it. Without "Remember me" it has no
    // Max-Age, so the browser forgets it when it closes.
    public ResponseCookie cookie(String token, boolean remember) {
        ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from(COOKIE, token)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/api");
        if (remember) {
            cookie.maxAge(REMEMBERED_FOR);
        }
        return cookie.build();
    }

    // Tells the browser to forget the cookie
    public ResponseCookie clearedCookie() {
        return ResponseCookie.from(COOKIE, "").httpOnly(true).secure(true).sameSite("Lax").path("/api")
                .maxAge(Duration.ZERO).build();
    }

    // Logins nobody has used for their whole lifetime
    @Scheduled(fixedDelayString = "PT6H", initialDelayString = "PT2M")
    @Transactional
    public void deleteExpired() {
        int deleted = loginTokenRepository.deleteExpired(clock.instant());
        if (deleted > 0) {
            log.info("deleted {} expired logins", deleted);
        }
    }

    private static Duration lifetime(boolean remember) {
        return remember ? REMEMBERED_FOR : NOT_REMEMBERED_FOR;
    }
}
