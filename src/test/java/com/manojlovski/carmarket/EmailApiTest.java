package com.manojlovski.carmarket;

import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.config.validation.PasswordRules;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.dto.response.VerifyEmailResponse;
import com.manojlovski.carmarket.model.Account;
import com.manojlovski.carmarket.model.EmailToken;
import com.manojlovski.carmarket.model.enums.EmailTokenPurpose;
import com.manojlovski.carmarket.repository.EmailTokenRepository;
import com.manojlovski.carmarket.service.impl.AccountEmailServiceImpl;
import com.manojlovski.carmarket.service.impl.AccountServiceImpl;
import com.manojlovski.carmarket.service.impl.UnverifiedAccountCleanup;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;
import static org.springframework.http.HttpStatus.TOO_MANY_REQUESTS;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

// Confirming the email and choosing a new password by email. Emails go to the log in the tests (no mail
// password is set), so the links are read from there. The site's address is set, as in production, to check
// that the links use it and never a request's Host header.
@ExtendWith(OutputCaptureExtension.class)
@TestPropertySource(properties = "app.public-url=https://cars.example")
class EmailApiTest extends IntegrationTest {

    private static final Pattern LINK = Pattern.compile("https://cars\\.example/(verify-email|reset-password)\\?token=([A-Za-z0-9_-]+)");

    @Autowired
    private EmailTokenRepository emailTokenRepository;

    @Autowired
    private UnverifiedAccountCleanup cleanup;

    @LocalServerPort
    private int port;

    @Test
    void signingUpSendsALinkThatConfirmsTheEmail(CapturedOutput output) {
        User user = signUpUnverified();
        assertThat(me(user).isEmailVerified()).isFalse();

        String email = awaitEmail(output, emailOf(user), "Потврди ја е-поштата", 1);
        assertThat(email).contains("Здраво " + user.username()).contains("во рок од 2 часа од регистрацијата")
                .contains("сметката ќе биде избришана");
        String token = token(email, "verify-email");

        ResponseEntity<VerifyEmailResponse> verified = rest.postForEntity("/api/accounts/verify-email",
                Map.of("token", token), VerifyEmailResponse.class);
        assertThat(verified.getStatusCode()).isEqualTo(OK);
        assertThat(verified.getBody().alreadyVerified()).isFalse();
        assertThat(me(user).isEmailVerified()).isTrue();

        // Opening it again later only says the email is confirmed
        ResponseEntity<Map> again = verify(token);
        assertThat(again.getStatusCode()).isEqualTo(OK);
        assertThat(again.getBody()).containsEntry("alreadyVerified", true);
        assertError(verify("not-a-real-token"), BAD_REQUEST, AccountEmailServiceImpl.LINK_INVALID);
        assertError(verify(""), BAD_REQUEST, null);
    }

    @Test
    void anExpiredLinkSaysSo(CapturedOutput output) {
        User user = signUpUnverified();
        String token = token(awaitEmail(output, emailOf(user), "Потврди ја е-поштата", 1), "verify-email");
        changeLinks(user, link -> link.setExpiresAt(Instant.now().minusSeconds(1)));

        assertError(verify(token), BAD_REQUEST, AccountEmailServiceImpl.LINK_EXPIRED);
        assertThat(me(user).isEmailVerified()).isFalse();
    }

    @Test
    void sendingAgainWaitsAMinuteStopsAtFiveADayAndReplacesTheOldLink(CapturedOutput output) {
        User user = signUpUnverified();
        String address = emailOf(user);
        String first = token(awaitEmail(output, address, "Потврди ја е-поштата", 1), "verify-email");

        // The sign-up email went out less than a minute ago
        assertError(resend(user), TOO_MANY_REQUESTS, "Wait a minute before asking for another email");

        oneMinuteLater(user);
        assertThat(resend(user).getStatusCode()).isEqualTo(NO_CONTENT);
        String second = token(awaitEmail(output, address, "Потврди ја е-поштата", 2), "verify-email");
        assertThat(second).isNotEqualTo(first);
        assertError(verify(first), BAD_REQUEST, AccountEmailServiceImpl.LINK_USED);

        // Emails 3, 4 and 5 of the day are fine, the sixth isn't
        for (int count = 3; count <= 5; count++) {
            oneMinuteLater(user);
            assertThat(resend(user).getStatusCode()).as("email %d", count).isEqualTo(NO_CONTENT);
        }
        oneMinuteLater(user);
        assertError(resend(user), TOO_MANY_REQUESTS, "You can get at most 5 of these emails a day");

        String last = token(awaitEmail(output, address, "Потврди ја е-поштата", 5), "verify-email");
        assertThat(verify(last).getStatusCode()).isEqualTo(OK);
        assertError(resend(user), CONFLICT, "Your email is already confirmed");
    }

    @Test
    void aLinkSentLateEndsWithTheAccountAndNoneIsSentOnceTheTimeIsUp(CapturedOutput output) {
        User user = signUpUnverified();
        awaitEmail(output, emailOf(user), "Потврди ја е-поштата", 1);
        Instant signedUp = Instant.now().minus(Duration.ofMinutes(110));
        setSignedUp(user, signedUp);
        oneMinuteLater(user);

        // 10 minutes before the account is deleted: the new link ends then too, not 2 hours from now
        assertThat(resend(user).getStatusCode()).isEqualTo(NO_CONTENT);
        EmailToken newest = emailTokenRepository.findFirstByAccountIdAndPurposeOrderByCreatedAtDesc(
                user.accountId(), EmailTokenPurpose.VERIFY_EMAIL).orElseThrow();
        assertThat(Duration.between(newest.getExpiresAt(), signedUp.plus(Duration.ofHours(2))).abs())
                .isLessThan(Duration.ofSeconds(1));

        setSignedUp(user, Instant.now().minus(Duration.ofHours(2)).minusSeconds(1));
        oneMinuteLater(user);
        assertError(resend(user), CONFLICT, AccountEmailServiceImpl.CONFIRM_TIME_UP);
    }

    @Test
    void passwordsMayHaveAtMost72Bytes(CapturedOutput output) {
        // 42 Cyrillic letters and a digit are 85 bytes, more than BCrypt takes (it would throw, answering 500)
        String tooLong = "Лозинка".repeat(6) + "1";
        String username = "bytes-" + UUID.randomUUID().toString().substring(0, 8);
        ResponseEntity<Map> signup = rest.postForEntity("/api/accounts",
                Map.of("username", username, "email", username + "@example.com", "password", tooLong), Map.class);
        assertError(signup, BAD_REQUEST, null);
        assertThat(signup.getBody().toString()).contains("at most 72 Latin or 36 Cyrillic letters");

        User user = signUp();
        forgot(emailOf(user));
        String token = token(awaitEmail(output, emailOf(user), "Нова лозинка за Car Market", 1), "reset-password");
        assertError(reset(token, tooLong), BAD_REQUEST, null);
        // 35 Cyrillic letters and 2 digits are 72 bytes, which is fine
        assertThat(reset(token, "Лозинка" + "лозинка".repeat(4) + "12").getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Test
    void newPasswordsNeed10CharactersAnUppercaseAndALowercaseLetterAndADigit() {
        for (String weak : List.of("Short-p1", "no-uppercase-password-1", "NO-LOWERCASE-PASSWORD-1",
                "No-digit-in-this-password")) {
            String username = "weak-" + UUID.randomUUID().toString().substring(0, 8);
            assertError(rest.postForEntity("/api/accounts", Map.of("username", username, "email",
                    username + "@example.com", "password", weak, "termsAccepted", true), Map.class), BAD_REQUEST,
                    PasswordRules.TOO_WEAK);
        }
        String username = "cyrillic-" + UUID.randomUUID().toString().substring(0, 8);
        assertThat(rest.postForEntity("/api/accounts", Map.of("username", username, "email",
                username + "@example.com", "password", "Лозинкало1", "termsAccepted", true), String.class).getStatusCode())
                .as("exactly 10, in Cyrillic").isEqualTo(CREATED);

        // In the settings: a new password follows the rules, the current one may stay as it is
        User user = signUp();
        String url = "/api/accounts/" + user.accountId();
        assertError(as(user).exchange(url, HttpMethod.PUT, new HttpEntity<>(Map.of("username", user.username(),
                        "email", emailOf(user), "password", "Short-p1", "currentPassword", PASSWORD)), Map.class),
                BAD_REQUEST, PasswordRules.TOO_WEAK);
        assertThat(as(user).exchange(url, HttpMethod.PUT, new HttpEntity<>(accountBody(user.username(), emailOf(user))),
                String.class).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void aPasswordFromBeforeTheRulesMayStayButNotBeChosenAgain() {
        String id = UUID.randomUUID().toString().substring(0, 8);
        Account old = saveOldAccount("old-" + id, "old-" + id + "@example.com");
        old.setPassword(passwordEncoder.encode("old-password"));
        accountRepository.save(old);
        // By email, which stays when the username changes
        TestRestTemplate asOld = rest.withBasicAuth(old.getEmail(), "old-password");
        String url = "/api/accounts/" + old.getId();

        Map<String, Object> keep = Map.of("username", "renamed-" + id, "email", old.getEmail(), "password", "old-password",
                "currentPassword", "old-password");
        assertThat(asOld.exchange(url, HttpMethod.PUT, new HttpEntity<>(keep), String.class).getStatusCode()).isEqualTo(OK);
        Map<String, Object> otherWeak = Map.of("username", "renamed-" + id, "email", old.getEmail(), "password", "new-password",
                "currentPassword", "old-password");
        assertError(asOld.exchange(url, HttpMethod.PUT, new HttpEntity<>(otherWeak), Map.class), BAD_REQUEST,
                PasswordRules.TOO_WEAK);
    }

    @Test
    void aWeakNewPasswordLeavesTheLinkUnused(CapturedOutput output) {
        User user = signUp();
        forgot(emailOf(user));
        String token = token(awaitEmail(output, emailOf(user), "Нова лозинка за Car Market", 1), "reset-password");

        assertError(reset(token, "brand-new-password"), BAD_REQUEST, PasswordRules.TOO_WEAK);
        assertThat(reset(token, "Brand-new-password-1").getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(rest.withBasicAuth(user.username(), "Brand-new-password-1").getForEntity("/api/accounts/me",
                String.class).getStatusCode()).isEqualTo(OK);
    }

    @Test
    void unconfirmedUsersCanLookAroundButNotSellOrReport(CapturedOutput output) {
        User seller = signUp();
        createCustomer(seller);
        String carId = createCar(seller, new BigDecimal("9000"));

        User user = signUpUnverified();
        assertThat(as(user).getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(OK);
        assertThat(as(user).getForEntity("/api/cars", String.class).getStatusCode()).isEqualTo(OK);

        assertError(as(user).postForEntity("/api/customers", customerBody("Not yet"), Map.class),
                FORBIDDEN, SecurityContext.EMAIL_NOT_VERIFIED);
        assertError(as(user).postForEntity("/api/cars", carForm(carBody("Audi", new BigDecimal("1")), JPEG), Map.class),
                FORBIDDEN, SecurityContext.EMAIL_NOT_VERIFIED);
        assertError(as(user).postForEntity("/api/reports", Map.of("carId", carId, "reason", "SPAM"), Map.class),
                FORBIDDEN, SecurityContext.EMAIL_NOT_VERIFIED);

        verify(token(awaitEmail(output, emailOf(user), "Потврди ја е-поштата", 1), "verify-email"));
        assertThat(as(user).postForEntity("/api/customers", customerBody("Confirmed"), String.class).getStatusCode())
                .isEqualTo(CREATED);
        assertThat(as(user).postForEntity("/api/reports", Map.of("carId", carId, "reason", "SPAM"), String.class)
                .getStatusCode()).isEqualTo(CREATED);
    }

    @Test
    void forgotPasswordAnswersTheSameForEveryEmailAndSetsANewPassword(CapturedOutput output) {
        User user = signUp();
        String address = emailOf(user);
        String nobody = "nobody-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";

        assertThat(forgot(address.toUpperCase()).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(forgot(nobody).getStatusCode()).isEqualTo(NO_CONTENT);

        String email = awaitEmail(output, address, "Нова лозинка за Car Market", 1);
        assertThat(email).contains("Линкот важи 1 час").contains("Лозинката не е сменета");
        assertThat(output.getAll()).doesNotContain("Email to " + nobody);

        String token = token(email, "reset-password");
        assertThat(reset(token, "Brand-new-password-1").getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(as(user).getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(rest.withBasicAuth(user.username(), "Brand-new-password-1").getForEntity("/api/accounts/me", String.class)
                .getStatusCode()).isEqualTo(OK);
        assertError(reset(token, "Another-password-2"), BAD_REQUEST, AccountEmailServiceImpl.LINK_USED);

        assertThat(awaitEmail(output, address, "Лозинката на Car Market е сменета", 1))
                .contains("https://cars.example/forgot-password");
    }

    @Test
    void aNewPasswordLinkWorksForAnHourAndConfirmsTheEmail(CapturedOutput output) {
        User user = signUpUnverified();
        String address = emailOf(user);

        forgot(address);
        String expired = token(awaitEmail(output, address, "Нова лозинка за Car Market", 1), "reset-password");
        changeLinks(user, link -> {
            if (link.getPurpose() == EmailTokenPurpose.RESET_PASSWORD) {
                link.setExpiresAt(Instant.now().minusSeconds(1));
            }
        });
        assertError(reset(expired, "Brand-new-password-1"), BAD_REQUEST, AccountEmailServiceImpl.LINK_EXPIRED);

        oneMinuteLater(user);
        forgot(address);
        String token = token(awaitEmail(output, address, "Нова лозинка за Car Market", 2), "reset-password");
        assertThat(reset(token, "Brand-new-password-1").getStatusCode()).isEqualTo(NO_CONTENT);
        // The link reached the inbox, so the email counts as confirmed
        AccountResponse account = rest.withBasicAuth(user.username(), "Brand-new-password-1")
                .getForObject("/api/accounts/me", AccountResponse.class);
        assertThat(account.isEmailVerified()).isTrue();
    }

    @Test
    void blockedAccountsGetNoNewPasswordEmail() {
        User user = signUp();
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setBlocked(true);
        accountRepository.save(account);

        assertThat(forgot(emailOf(user)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(emailTokenRepository.findAllByAccountIdOrderByCreatedAt(user.accountId()))
                .noneMatch(link -> link.getPurpose() == EmailTokenPurpose.RESET_PASSWORD);
    }

    @Test
    void theEmailCannotBeChanged() {
        User user = signUp();
        String url = "/api/accounts/" + user.accountId();

        ResponseEntity<Map> changed = as(user).exchange(url, HttpMethod.PUT,
                new HttpEntity<>(accountBody(user.username(), "someone-else@example.com")), Map.class);
        assertError(changed, BAD_REQUEST, AccountServiceImpl.EMAIL_CANNOT_CHANGE);

        // The same email in other letters is the same email
        ResponseEntity<AccountResponse> same = as(user).exchange(url, HttpMethod.PUT,
                new HttpEntity<>(accountBody(user.username(), emailOf(user).toUpperCase())), AccountResponse.class);
        assertThat(same.getStatusCode()).isEqualTo(OK);
        assertThat(same.getBody().getEmail()).isEqualTo(emailOf(user));
    }

    @Test
    void anEmailIsOneAccountInAnyLettersAndMayBeLong() {
        String id = UUID.randomUUID().toString().substring(0, 8);
        ResponseEntity<AccountResponse> ana = rest.postForEntity("/api/accounts",
                accountBody("ana-" + id, "Ana-" + id + "@Example.com"), AccountResponse.class);
        assertThat(ana.getStatusCode()).isEqualTo(CREATED);
        assertThat(ana.getBody().getEmail()).isEqualTo("ana-" + id + "@example.com");

        // Unconfirmed: whoever signs up again with it is pointed to their inbox or a new password
        ResponseEntity<Map> again = rest.postForEntity("/api/accounts",
                accountBody("ana2-" + id, "ana-" + id + "@example.com"), Map.class);
        assertError(again, CONFLICT, AccountServiceImpl.EMAIL_AWAITS_CONFIRMATION);
        // Logging in with the email works in any letters
        assertThat(rest.withBasicAuth("ANA-" + id + "@EXAMPLE.COM", PASSWORD).getForEntity("/api/accounts/me", String.class)
                .getStatusCode()).isEqualTo(OK);

        String longAddress = "l" + id + "x".repeat(39) + "@example.com";
        assertThat(longAddress).hasSize(60);
        assertThat(rest.postForEntity("/api/accounts", accountBody("long-" + id, longAddress), String.class)
                .getStatusCode()).isEqualTo(CREATED);
    }

    @Test
    void unconfirmedAccountsAreDeletedTwoHoursAfterSigningUp() {
        User old = signUpUnverified();
        User young = signUpUnverified();
        User confirmed = signUp();
        User admin = makeAdmin(signUpUnverified());
        for (User user : List.of(old, confirmed, admin)) {
            Account account = accountRepository.findById(user.accountId()).orElseThrow();
            account.setCreatedAt(Instant.now().minus(Duration.ofHours(2)).minusSeconds(60));
            accountRepository.save(account);
        }
        // Email links are kept for 7 days
        changeLinks(young, link -> link.setCreatedAt(Instant.now().minus(Duration.ofDays(8))));

        cleanup.deleteExpired();

        assertThat(accountRepository.findById(old.accountId())).isEmpty();
        assertThat(accountRepository.findById(young.accountId())).isPresent();
        assertThat(accountRepository.findById(confirmed.accountId())).isPresent();
        assertThat(accountRepository.findById(admin.accountId())).isPresent();
        assertThat(emailTokenRepository.findAllByAccountIdOrderByCreatedAt(young.accountId())).isEmpty();
        // Whoever was logged in to the deleted account is logged out on their next request
        assertThat(as(old).getForEntity("/api/accounts/me", String.class).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }

    @Test
    void linksStartWithTheSitesAddressWhateverHostTheRequestNames(CapturedOutput output) throws IOException {
        String username = "host-" + UUID.randomUUID().toString().substring(0, 8);
        String json = "{\"username\":\"" + username + "\",\"email\":\"" + username + "@example.com\",\"password\":\""
                + PASSWORD + "\",\"termsAccepted\":true}";

        assertThat(postWithHost("/api/accounts", "evil.example", json)).isEqualTo(CREATED.value());

        String email = awaitEmail(output, username + "@example.com", "Потврди ја е-поштата", 1);
        assertThat(email).contains("https://cars.example/verify-email?token=").doesNotContain("evil.example");
    }

    @Test
    void emailsAreInEnglishWhenTheRequestAsksForEnglishFirst(CapturedOutput output) {
        String username = "en-" + UUID.randomUUID().toString().substring(0, 8);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9");
        assertThat(rest.postForEntity("/api/accounts",
                new HttpEntity<>(accountBody(username, username + "@example.com"), headers), String.class)
                .getStatusCode()).isEqualTo(CREATED);

        String email = awaitEmail(output, username + "@example.com", "Confirm your email", 1);
        assertThat(email).contains("Hi " + username).contains("Confirm it within 2 hours of signing up");
    }

    @Test
    void emailsAreInMacedonianWhenTheRequestAsksForIt(CapturedOutput output) {
        String username = "mk-" + UUID.randomUUID().toString().substring(0, 8);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, "mk");
        assertThat(rest.postForEntity("/api/accounts",
                new HttpEntity<>(accountBody(username, username + "@example.com"), headers), String.class)
                .getStatusCode()).isEqualTo(CREATED);

        String email = awaitEmail(output, username + "@example.com", "Потврди ја е-поштата", 1);
        assertThat(email).contains("Здраво " + username).contains("во рок од 2 часа од регистрацијата");
    }

    @Test
    void emailsAreInAlbanianWhenTheRequestAsksForIt(CapturedOutput output) {
        String username = "sq-" + UUID.randomUUID().toString().substring(0, 8);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.ACCEPT_LANGUAGE, "sq");
        assertThat(rest.postForEntity("/api/accounts",
                new HttpEntity<>(accountBody(username, username + "@example.com"), headers), String.class)
                .getStatusCode()).isEqualTo(CREATED);

        String email = awaitEmail(output, username + "@example.com", "Konfirmo email-in për Car Market", 1);
        assertThat(email).contains("Përshëndetje " + username).contains("brenda 2 orëve nga regjistrimi");
    }

    // ---------- Helpers ----------

    private static String emailOf(User user) {
        return user.username() + "@example.com";
    }

    private AccountResponse me(User user) {
        return as(user).getForObject("/api/accounts/me", AccountResponse.class);
    }

    private ResponseEntity<Map> verify(String token) {
        return rest.postForEntity("/api/accounts/verify-email", Map.of("token", token), Map.class);
    }

    private ResponseEntity<Map> resend(User user) {
        return as(user).postForEntity("/api/accounts/me/resend-verification", null, Map.class);
    }

    private ResponseEntity<Void> forgot(String email) {
        return rest.postForEntity("/api/accounts/forgot-password", Map.of("email", email), Void.class);
    }

    private ResponseEntity<Map> reset(String token, String password) {
        return rest.postForEntity("/api/accounts/reset-password", Map.of("token", token, "password", password), Map.class);
    }

    // message null: any 400, e.g. from validation
    private static void assertError(ResponseEntity<Map> response, HttpStatus status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        if (message != null) {
            assertThat(response.getBody()).containsEntry("message", message);
        }
    }

    private void setSignedUp(User user, Instant when) {
        Account account = accountRepository.findById(user.accountId()).orElseThrow();
        account.setCreatedAt(when);
        accountRepository.save(account);
    }

    // Moves the account's email links a minute into the past, as if a minute had gone by
    private void oneMinuteLater(User user) {
        changeLinks(user, link -> link.setCreatedAt(link.getCreatedAt().minus(Duration.ofMinutes(1)).minusSeconds(1)));
    }

    private void changeLinks(User user, Consumer<EmailToken> change) {
        List<EmailToken> links = emailTokenRepository.findAllByAccountIdOrderByCreatedAt(user.accountId());
        links.forEach(change);
        emailTokenRepository.saveAll(links);
    }

    // The number-th email (counting from 1) to this address whose subject has these words. Emails are sent in
    // the background, so this waits for it, up to 10 seconds.
    private static String awaitEmail(CapturedOutput output, String address, String subject, int number) {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (true) {
            List<String> emails = emailsTo(output.getAll(), address).stream()
                    .filter(email -> email.lines().findFirst().orElse("").contains(subject))
                    .toList();
            if (emails.size() >= number) {
                return emails.get(number - 1);
            }
            if (System.nanoTime() > deadline) {
                fail("No email number %d to %s about \"%s\". The log:%n%s", number, address, subject, output.getAll());
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    // Each email LoggingEmailSender wrote for this address: its first line (with the subject) and its text
    private static List<String> emailsTo(String log, String address) {
        String start = "Email to " + address + " ";
        List<String> emails = new ArrayList<>();
        for (int at = log.indexOf(start); at >= 0; at = log.indexOf(start, at + 1)) {
            int end = log.indexOf("\nCar Market", at);
            emails.add(log.substring(at, end < 0 ? log.length() : end));
        }
        return emails;
    }

    private static String token(String email, String page) {
        Matcher matcher = LINK.matcher(email);
        while (matcher.find()) {
            if (matcher.group(1).equals(page)) {
                return matcher.group(2);
            }
        }
        throw new AssertionError("No " + page + " link in:\n" + email);
    }

    // A request with a Host header of our choosing, which HTTP clients in Java don't allow setting
    private int postWithHost(String path, String host, String json) throws IOException {
        try (Socket socket = new Socket("localhost", port)) {
            byte[] body = json.getBytes(StandardCharsets.UTF_8);
            String head = "POST " + path + " HTTP/1.1\r\nHost: " + host + "\r\nContent-Type: application/json\r\n"
                    + "Content-Length: " + body.length + "\r\nConnection: close\r\n\r\n";
            OutputStream out = socket.getOutputStream();
            out.write(head.getBytes(StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
            String statusLine = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII))
                    .readLine();
            return Integer.parseInt(statusLine.split(" ")[1]);
        }
    }
}
