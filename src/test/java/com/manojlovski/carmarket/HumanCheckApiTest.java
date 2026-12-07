package com.manojlovski.carmarket;

import com.manojlovski.carmarket.config.security.HumanCheck;
import com.manojlovski.carmarket.config.security.TurnstileClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE;

// The "are you human" check with its keys set, as in production. Cloudflare is stood in for: it accepts only
// the answer "human", and "unreachable" plays it being down.
@TestPropertySource(properties = {"app.turnstile.site-key=test-site-key", "app.turnstile.secret-key=test-secret"})
class HumanCheckApiTest extends IntegrationTest {

    @MockitoBean
    private TurnstileClient turnstile;

    @BeforeEach
    void cloudflare() {
        when(turnstile.verify(eq("test-secret"), any(), any())).thenAnswer(call -> switch ((String) call.getArgument(1)) {
            case "human" -> true;
            case "unreachable" -> throw new ResourceAccessException("Cloudflare is down");
            default -> false;
        });
    }

    @Test
    void signingUpNeedsARealAnswer() {
        assertRefused(signUp(null), BAD_REQUEST, HumanCheck.NOT_CONFIRMED);
        assertRefused(signUp("robot"), BAD_REQUEST, HumanCheck.NOT_CONFIRMED);
        assertThat(signUp("human").getStatusCode()).isEqualTo(CREATED);
    }

    @Test
    void forgotPasswordNeedsARealAnswer() {
        assertRefused(forgotPassword(null), BAD_REQUEST, HumanCheck.NOT_CONFIRMED);
        assertThat(forgotPassword("human").getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Test
    void cloudflareBeingDownIsntAServerError() {
        assertRefused(signUp("unreachable"), SERVICE_UNAVAILABLE, HumanCheck.UNAVAILABLE);
    }

    @Test
    void thePageGetsTheSiteKeyButNeverTheSecret() {
        String page = rest.getForObject("/signup", String.class);
        assertThat(page).contains("<meta name=\"turnstile-site-key\" content=\"test-site-key\">")
                .doesNotContain("test-secret");
    }

    @Test
    void oneKeyWithoutTheOtherStopsTheStart() {
        TurnstileClient client = mock(TurnstileClient.class);
        assertThatThrownBy(() -> new HumanCheck(client, "site-key", "")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new HumanCheck(client, "", "secret")).isInstanceOf(IllegalStateException.class);
    }

    private ResponseEntity<Map> signUp(String answer) {
        String username = "user-" + UUID.randomUUID().toString().substring(0, 8);
        return rest.exchange("/api/accounts", POST,
                new HttpEntity<>(accountBody(username, username + "@example.com"), answering(answer)), Map.class);
    }

    private ResponseEntity<Map> forgotPassword(String answer) {
        return rest.exchange("/api/accounts/forgot-password", POST,
                new HttpEntity<>(Map.of("email", "someone@example.com"), answering(answer)), Map.class);
    }

    private static HttpHeaders answering(String answer) {
        HttpHeaders headers = new HttpHeaders();
        if (answer != null) {
            headers.set(HumanCheck.TOKEN_HEADER, answer);
        }
        return headers;
    }

    private static void assertRefused(ResponseEntity<Map> response, Object status, String message) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getBody().get("message")).isEqualTo(message);
    }
}
