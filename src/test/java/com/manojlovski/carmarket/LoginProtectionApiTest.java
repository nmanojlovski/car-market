package com.manojlovski.carmarket;

import com.manojlovski.carmarket.config.security.SecurityConfig;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.model.Account;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

// The limits on wrong passwords, sign-ups and "forgot password", with their real values (IntegrationTest turns
// them off for the other tests). Each test acts from addresses of its own, given in a header the app is told to
// trust here, so the tests don't use up each other's limits. Time is moved forward instead of waited for.
@TestPropertySource(properties = {
        "app.limits.login-failures-per-account=10",
        "app.limits.login-failures-per-ip=50",
        "app.limits.signups-per-ip-per-hour=5",
        "app.limits.forgot-passwords-per-ip-per-hour=10",
        "app.client-ip-header=" + LoginProtectionApiTest.IP_HEADER})
class LoginProtectionApiTest extends IntegrationTest {

    static final String IP_HEADER = "X-Test-Client-Ip";
    private static final String WRONG = "Wrong-password-2026";
    private static final AtomicInteger NEXT_ADDRESS = new AtomicInteger();
    private static final MovableClock CLOCK = new MovableClock();

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Test
    void tenWrongPasswordsMakeEvenTheRightOneWait() {
        String ip = newAddress();
        User user = signUpFrom(newAddress());
        for (int i = 0; i < 10; i++) {
            assertThat(login(user.username(), WRONG, ip).getStatusCode()).isEqualTo(UNAUTHORIZED);
        }

        ResponseEntity<Map> refused = login(user.username(), PASSWORD, ip);
        assertThat(refused.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(refused.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isEqualTo("900");
        assertThat(refused.getBody().get("message")).isEqualTo("Too many failed logins. Try again in 15 minutes.");

        CLOCK.forward(Duration.ofMinutes(14));
        assertThat(login(user.username(), PASSWORD, ip).getBody().get("message"))
                .isEqualTo("Too many failed logins. Try again in 1 minute.");
        CLOCK.forward(Duration.ofMinutes(1));
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void theRightPasswordStartsTheCountOver() {
        String ip = newAddress();
        User user = signUpFrom(newAddress());
        for (int i = 0; i < 9; i++) {
            login(user.username(), WRONG, ip);
        }
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(OK);
        for (int i = 0; i < 9; i++) {
            login(user.username(), WRONG, ip);
        }
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void onlyTheGuessingAddressWaitsNotTheAccount() {
        String guesser = newAddress();
        User user = signUpFrom(newAddress());
        for (int i = 0; i < 10; i++) {
            login(user.username(), WRONG, guesser);
        }
        assertThat(login(user.username(), PASSWORD, guesser).getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(login(user.username(), PASSWORD, newAddress()).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void guessingAtManyAccountsMakesTheAddressWait() {
        String guesser = newAddress();
        for (int i = 0; i < 50; i++) {
            assertThat(login("nobody-" + i + "-" + guesser, WRONG, guesser).getStatusCode()).isEqualTo(UNAUTHORIZED);
        }
        User user = signUpFrom(newAddress());
        assertThat(login(user.username(), PASSWORD, guesser).getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(login(user.username(), PASSWORD, newAddress()).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void upperAndLowerCaseCountTogether() {
        String ip = newAddress();
        User user = signUpFrom(newAddress());
        for (int i = 0; i < 5; i++) {
            login(user.username().toUpperCase(), WRONG, ip);
            login(user.username(), WRONG, ip);
        }
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
    }

    // The web page logs in at /api/auth/login (see LoginTokens); wrong passwords there count with the others
    @Test
    void thePageLoginSharesTheLimit() {
        String ip = newAddress();
        User user = signUpFrom(newAddress());
        for (int i = 0; i < 5; i++) {
            assertThat(pageLogin(user.username(), WRONG, ip).getStatusCode()).isEqualTo(UNAUTHORIZED);
            login(user.username(), WRONG, ip);
        }

        ResponseEntity<Map> refused = pageLogin(user.username(), PASSWORD, ip);
        assertThat(refused.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(refused.getHeaders().get(HttpHeaders.SET_COOKIE)).as("no login").isNull();
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(pageLogin(user.username(), PASSWORD, newAddress()).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void wrongEmailsCountForTheEmail() {
        String ip = newAddress();
        User user = signUpFrom(newAddress());
        String email = user.username() + "@example.com";
        for (int i = 0; i < 10; i++) {
            login(email, WRONG, ip);
        }
        assertThat(login(email, PASSWORD, ip).getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        // A different login for the same account: the limit is on what was typed, from where
        assertThat(login(user.username(), PASSWORD, ip).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void aBlockedAccountIsStillToldSo() {
        User user = signUpFrom(newAddress());
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setBlocked(true);
        accountRepository.save(account);

        ResponseEntity<Map> response = login(user.username(), PASSWORD, newAddress());
        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getBody().get("message")).isEqualTo(SecurityConfig.BLOCKED_MESSAGE);
    }

    @Test
    void fiveNewAccountsAnHourFromOneAddress() {
        String ip = newAddress();
        for (int i = 0; i < 5; i++) {
            assertThat(signUp(newUsername(), ip).getStatusCode()).isEqualTo(CREATED);
        }
        ResponseEntity<Map> refused = rest.exchange("/api/accounts", POST,
                new HttpEntity<>(accountBody(newUsername(), newUsername() + "@example.com"), from(ip)), Map.class);
        assertThat(refused.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(refused.getBody().get("message"))
                .isEqualTo("Too many new accounts from this address. Try again in 60 minutes.");
        assertThat(signUp(newUsername(), newAddress()).getStatusCode()).isEqualTo(CREATED);

        CLOCK.forward(Duration.ofHours(1));
        assertThat(signUp(newUsername(), ip).getStatusCode()).isEqualTo(CREATED);
    }

    @Test
    void aTakenUsernameDoesntUseUpTheHour() {
        String ip = newAddress();
        String taken = newUsername();
        assertThat(signUp(taken, ip).getStatusCode()).isEqualTo(CREATED);
        for (int i = 0; i < 10; i++) {
            assertThat(signUp(taken, ip).getStatusCode()).isEqualTo(CONFLICT);
        }
        for (int i = 0; i < 4; i++) {
            assertThat(signUp(newUsername(), ip).getStatusCode()).isEqualTo(CREATED);
        }
    }

    @Test
    void tenForgotPasswordsAnHourFromOneAddress() {
        String ip = newAddress();
        for (int i = 0; i < 10; i++) {
            assertThat(forgotPassword(ip).getStatusCode()).isEqualTo(NO_CONTENT);
        }
        ResponseEntity<Map> refused = forgotPassword(ip);
        assertThat(refused.getStatusCode()).isEqualTo(TOO_MANY_REQUESTS);
        assertThat(refused.getBody().get("message"))
                .isEqualTo("Too many password requests from this address. Try again in 60 minutes.");
        assertThat(forgotPassword(newAddress()).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Test
    void thePageHasNoHumanCheckWhileItsKeysArentSet() {
        assertThat(rest.getForObject("/signup", String.class)).doesNotContain("turnstile-site-key");
    }

    // ---------- Helpers ----------

    private ResponseEntity<Map> login(String login, String password, String ip) {
        HttpHeaders headers = from(ip);
        headers.setBasicAuth(login, password);
        return rest.exchange("/api/accounts/me", GET, new HttpEntity<>(headers), Map.class);
    }

    private ResponseEntity<Map> pageLogin(String login, String password, String ip) {
        return rest.exchange("/api/auth/login", POST,
                new HttpEntity<>(Map.of("login", login, "password", password, "remember", true), from(ip)), Map.class);
    }

    private User signUpFrom(String ip) {
        String username = newUsername();
        ResponseEntity<AccountResponse> response = rest.exchange("/api/accounts", POST,
                new HttpEntity<>(accountBody(username, username + "@example.com"), from(ip)), AccountResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(CREATED);
        return new User(username, response.getBody().getId());
    }

    private ResponseEntity<String> signUp(String username, String ip) {
        return rest.exchange("/api/accounts", POST,
                new HttpEntity<>(accountBody(username, username + "@example.com"), from(ip)), String.class);
    }

    private ResponseEntity<Map> forgotPassword(String ip) {
        return rest.exchange("/api/accounts/forgot-password", POST,
                new HttpEntity<>(Map.of("email", newUsername() + "@example.com"), from(ip)), Map.class);
    }

    private static HttpHeaders from(String ip) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(IP_HEADER, ip);
        return headers;
    }

    private static String newAddress() {
        int n = NEXT_ADDRESS.incrementAndGet();
        return "10." + (n >> 16 & 255) + "." + (n >> 8 & 255) + "." + (n & 255);
    }

    private static String newUsername() {
        return "user-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
