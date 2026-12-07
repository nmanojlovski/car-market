package com.manojlovski.carmarket.config.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

// Cloudflare Turnstile, the "are you human" check on the sign-up and "forgot password" forms. The page shows the
// widget and sends its answer in the X-Turnstile-Token header; this asks Cloudflare whether it is real. Off,
// and every request passes, while TURNSTILE_SITE_KEY and TURNSTILE_SECRET_KEY aren't set: locally and in the
// tests. See the README's "Limits on logins and sign-ups".
@Slf4j
@Component
public class HumanCheck {

    public static final String TOKEN_HEADER = "X-Turnstile-Token";
    // The web page looks for these to show its own text
    public static final String NOT_CONFIRMED = "Confirm that you're not a robot";
    public static final String UNAVAILABLE = "The check that you're not a robot isn't working right now";

    private final TurnstileClient client;
    private final String siteKey;
    private final String secretKey;

    public HumanCheck(TurnstileClient client,
                      @Value("${app.turnstile.site-key:}") String siteKey,
                      @Value("${app.turnstile.secret-key:}") String secretKey) {
        this.client = client;
        this.siteKey = siteKey.strip();
        this.secretKey = secretKey.strip();
        // One key without the other would show a widget whose answer is never checked, or check for a widget that
        // is never shown. Better to find out at the start than with the first sign-up.
        if (this.siteKey.isEmpty() != this.secretKey.isEmpty()) {
            throw new IllegalStateException("Set both TURNSTILE_SITE_KEY and TURNSTILE_SECRET_KEY, or neither");
        }
        if (!isOn()) {
            log.info("The \"are you human\" check is off: TURNSTILE_SITE_KEY and TURNSTILE_SECRET_KEY aren't set");
        }
    }

    public boolean isOn() {
        return !siteKey.isEmpty();
    }

    // For the page (PageHtml), which needs it to show the widget. Null while the check is off.
    public String siteKey() {
        return isOn() ? siteKey : null;
    }

    // Throws 400 unless the request carries a real answer from the widget, and 503 when Cloudflare can't say
    public void require(HttpServletRequest request, String ip) {
        if (!isOn()) {
            return;
        }
        String token = request.getHeader(TOKEN_HEADER);
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, NOT_CONFIRMED);
        }
        boolean human;
        try {
            human = client.verify(secretKey, token.strip(), ip);
        } catch (RestClientException e) {
            log.warn("Couldn't reach Cloudflare to check a Turnstile answer", e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, UNAVAILABLE);
        }
        if (!human) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, NOT_CONFIRMED);
        }
    }
}
