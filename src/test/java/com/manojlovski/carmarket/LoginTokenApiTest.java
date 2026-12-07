package com.manojlovski.carmarket;

import com.manojlovski.carmarket.config.security.LoginTokens;
import com.manojlovski.carmarket.config.security.SecurityConfig;
import com.manojlovski.carmarket.controller.AuthController;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.email.EmailTokens;
import com.manojlovski.carmarket.model.LoginToken;
import com.manojlovski.carmarket.repository.LoginTokenRepository;
import com.manojlovski.carmarket.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.convention.TestBean;

import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

// Staying logged in on the web page with a cookie (see LoginTokens): how long a login lasts, and everything that
// ends it. Time is moved forward instead of waited for.
class LoginTokenApiTest extends IntegrationTest {

    private static final MovableClock CLOCK = new MovableClock();

    @TestBean
    private Clock clock;

    static Clock clock() {
        return CLOCK;
    }

    @Autowired
    private LoginTokenRepository loginTokenRepository;

    // What the browser got back from logging in: the token and the whole Set-Cookie line
    private record Login(String token, String setCookie, AccountResponse account) {
    }

    @Test
    void aRememberedLoginIsACookieTheScriptsCantRead() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);

        assertThat(login.account().getUsername()).isEqualTo(user.username());
        assertThat(login.setCookie()).startsWith(LoginTokens.COOKIE + "=" + login.token())
                .contains("Path=/api", "Max-Age=2592000", "Secure", "HttpOnly", "SameSite=Lax");
        assertThat(me(login.token())).isEqualTo(OK);

        // The database has only a hash of the token
        LoginToken saved = loginTokenRepository.findByTokenHash(EmailTokens.hash(login.token())).orElseThrow();
        assertThat(saved.getTokenHash()).isNotEqualTo(login.token());
        assertThat(saved.isRemember()).isTrue();
    }

    @Test
    void theEmailLogsInTooAndWrongPasswordsDont() {
        User user = signUp();
        assertThat(logIn(user.username() + "@example.com", PASSWORD, false).account().getId())
                .isEqualTo(user.accountId());

        ResponseEntity<Map> wrong = rest.postForEntity("/api/auth/login",
                Map.of("login", user.username(), "password", "Wrong-password-1", "remember", true), Map.class);
        assertThat(wrong.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(wrong.getBody().get("message")).isEqualTo(AuthController.WRONG_LOGIN);
        assertThat(wrong.getHeaders().get(HttpHeaders.SET_COOKIE)).isNull();
    }

    @Test
    void aRememberedLoginLasts30DaysFromItsLastUse() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);

        CLOCK.forward(Duration.ofDays(29));
        ResponseEntity<String> used = get("/api/accounts/me", login.token());
        assertThat(used.getStatusCode()).isEqualTo(OK);
        assertThat(used.getHeaders().getFirst(HttpHeaders.SET_COOKIE))
                .as("the browser keeps the cookie 30 more days").contains("Max-Age=2592000");
        CLOCK.forward(Duration.ofDays(29));
        assertThat(me(login.token())).isEqualTo(OK);

        CLOCK.forward(Duration.ofDays(31));
        ResponseEntity<String> expired = get("/api/accounts/me", login.token());
        assertThat(expired.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(expired.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).as("cleared").contains("Max-Age=0");
    }

    @Test
    void withoutRememberMeTheCookieGoesWithTheBrowserAndTheLoginAfter12IdleHours() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, false);
        assertThat(login.setCookie()).doesNotContain("Max-Age");

        CLOCK.forward(Duration.ofHours(11));
        assertThat(me(login.token())).isEqualTo(OK);
        CLOCK.forward(Duration.ofHours(11));
        assertThat(me(login.token())).as("used 11 hours ago").isEqualTo(OK);
        CLOCK.forward(Duration.ofHours(13));
        assertThat(me(login.token())).isEqualTo(UNAUTHORIZED);
    }

    @Test
    void loggingOutEndsOnlyThisBrowser() {
        User user = signUp();
        Login here = logIn(user.username(), PASSWORD, true);
        Login there = logIn(user.username(), PASSWORD, true);

        ResponseEntity<String> loggedOut = send(POST, "/api/auth/logout", here.token(), null);
        assertThat(loggedOut.getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(loggedOut.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");
        assertThat(me(here.token())).isEqualTo(UNAUTHORIZED);
        assertThat(me(there.token())).isEqualTo(OK);
        assertThat(send(POST, "/api/auth/logout", here.token(), null).getStatusCode()).as("again").isEqualTo(NO_CONTENT);
    }

    @Test
    void loggingOutEverywhereEndsEveryBrowser() {
        User user = signUp();
        Login here = logIn(user.username(), PASSWORD, true);
        Login there = logIn(user.username(), PASSWORD, false);

        assertThat(send(POST, "/api/auth/logout-everywhere", here.token(), null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(me(here.token())).isEqualTo(UNAUTHORIZED);
        assertThat(me(there.token())).isEqualTo(UNAUTHORIZED);
        assertThat(send(POST, "/api/auth/logout-everywhere", null, null).getStatusCode()).as("needs a login")
                .isEqualTo(UNAUTHORIZED);
    }

    @Test
    void aNewPasswordLogsOutEveryOtherBrowser() {
        User user = signUp();
        Login here = logIn(user.username(), PASSWORD, true);
        Login there = logIn(user.username(), PASSWORD, true);

        Map<String, Object> keepPassword = new HashMap<>(accountBody("renamed-" + user.username(), user.username() + "@example.com"));
        assertThat(send(PUT, "/api/accounts/" + user.accountId(), here.token(), keepPassword).getStatusCode())
                .isEqualTo(OK);
        assertThat(me(there.token())).as("a new username changes nothing").isEqualTo(OK);

        Map<String, Object> newPassword = new HashMap<>(keepPassword);
        newPassword.put("password", "Another-password-2026");
        assertThat(send(PUT, "/api/accounts/" + user.accountId(), here.token(), newPassword).getStatusCode())
                .isEqualTo(OK);
        assertThat(me(here.token())).isEqualTo(OK);
        assertThat(me(there.token())).isEqualTo(UNAUTHORIZED);
    }

    @Test
    void changingTheAccountAsksForTheCurrentPassword() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);
        Map<String, Object> body = new HashMap<>(accountBody(user.username(), user.username() + "@example.com"));
        body.put("password", "Taken-over-2026");

        body.put("currentPassword", "Not-the-password-1");
        ResponseEntity<Map> wrong = rest.exchange("/api/accounts/" + user.accountId(), PUT,
                new HttpEntity<>(body, page(login.token())), Map.class);
        assertThat(wrong.getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(wrong.getBody().get("message")).isEqualTo(AccountServiceImpl.CURRENT_PASSWORD_WRONG);

        body.remove("currentPassword");
        assertThat(send(PUT, "/api/accounts/" + user.accountId(), login.token(), body).getStatusCode())
                .isEqualTo(BAD_REQUEST);
        assertThat(logIn(user.username(), PASSWORD, false).account()).as("the password stayed").isNotNull();
    }

    @Test
    void blockingLogsOutAtOnce() {
        User admin = makeAdmin(signUp());
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);

        assertThat(super.send(admin, PUT, "/api/admin/accounts/" + user.accountId() + "/block", null)).isEqualTo(OK);
        assertThat(me(login.token())).isEqualTo(UNAUTHORIZED);

        ResponseEntity<Map> blocked = rest.postForEntity("/api/auth/login",
                Map.of("login", user.username(), "password", PASSWORD, "remember", true), Map.class);
        assertThat(blocked.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(blocked.getBody().get("message")).isEqualTo(SecurityConfig.BLOCKED_MESSAGE);
    }

    @Test
    void deletingTheAccountEndsItsLogins() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);

        assertThat(send(DELETE, "/api/accounts/" + user.accountId(), login.token(), null).getStatusCode()).isEqualTo(OK);
        assertThat(loginTokenRepository.findByTokenHash(EmailTokens.hash(login.token()))).isEmpty();
    }

    // Other sites can make a browser send its cookies, but not with the header our page adds: such a request
    // changes nothing. Reading needs no header.
    @Test
    void aCookieWithoutThePagesMarkCantChangeAnything() {
        User user = signUp();
        Login login = logIn(user.username(), PASSWORD, true);
        HttpHeaders cookieOnly = new HttpHeaders();
        cookieOnly.add(HttpHeaders.COOKIE, LoginTokens.COOKIE + "=" + login.token());

        assertThat(rest.exchange("/api/accounts/" + user.accountId(), DELETE, new HttpEntity<>(cookieOnly), String.class)
                .getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.exchange("/api/auth/logout-everywhere", POST, new HttpEntity<>(cookieOnly), String.class)
                .getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.exchange("/api/accounts/me", GET, new HttpEntity<>(cookieOnly), String.class)
                .getStatusCode()).isEqualTo(OK);
        assertThat(me(login.token())).as("still logged in").isEqualTo(OK);
    }

    @Test
    void aMadeUpCookieIsNoLogin() {
        ResponseEntity<String> response = get("/api/accounts/me", EmailTokens.newToken());
        assertThat(response.getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");
        assertThat(get("/api/cars", EmailTokens.newToken()).getStatusCode()).as("public pages still work")
                .isEqualTo(OK);
    }

    private Login logIn(String login, String password, boolean remember) {
        ResponseEntity<AccountResponse> response = rest.postForEntity("/api/auth/login",
                Map.of("login", login, "password", password, "remember", remember), AccountResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(OK);
        List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
        assertThat(cookies).hasSize(1);
        String setCookie = cookies.getFirst();
        String token = setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));
        return new Login(token, setCookie, response.getBody());
    }

    private HttpStatusCode me(String token) {
        return get("/api/accounts/me", token).getStatusCode();
    }

    private ResponseEntity<String> get(String url, String token) {
        return rest.exchange(url, GET, new HttpEntity<>(page(token)), String.class);
    }

    private ResponseEntity<String> send(HttpMethod method, String url, String token, Object body) {
        return rest.exchange(url, method, new HttpEntity<>(body, page(token)), String.class);
    }

    // A request as the web page makes it: with the cookie (when there is one) and its X-Requested-With mark
    private static HttpHeaders page(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Requested-With", "XMLHttpRequest");
        if (token != null) {
            headers.add(HttpHeaders.COOKIE, LoginTokens.COOKIE + "=" + token);
        }
        return headers;
    }
}
