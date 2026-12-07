package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.config.exception.TooManyRequestsException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

// Runs just before HTTP Basic login (see SecurityConfig). A login from an address that has guessed wrong too
// often is turned away with 429 before its password is even checked, so a blocked guesser can't tell when they
// got it right and doesn't make the server spend time on BCrypt. Afterwards it tells LoginThrottle how the
// login went. Requests without a login aren't touched.
@RequiredArgsConstructor
public class LoginThrottleFilter extends OncePerRequestFilter {

    // Set by SecurityConfig.refuseLogin when the username or the password was wrong (not for a blocked account)
    public static final String WRONG_PASSWORD = LoginThrottleFilter.class.getName() + ".wrongPassword";

    private final LoginThrottle throttle;
    private final ClientIp clientIp;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String login = basicLogin(request);
        if (login == null) {
            chain.doFilter(request, response);
            return;
        }
        String ip = clientIp.of(request);
        Optional<TooManyRequestsException> refusal = throttle.refusal(ip, login);
        if (refusal.isPresent()) {
            refusal.get().send(response);
            return;
        }

        chain.doFilter(request, response);

        if (request.getAttribute(WRONG_PASSWORD) != null) {
            throttle.failed(ip, login);
        } else if (loggedIn()) {
            throttle.succeeded(ip, login);
        }
    }

    // The username or email of an HTTP Basic login, in lower case so "Ana" and "ana" count together; null when
    // the request has none (or one too broken to read, which Spring Security then refuses on its own)
    private static String basicLogin(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6)) {
            return null;
        }
        String decoded;
        try {
            decoded = new String(Base64.getDecoder().decode(header.substring(6).strip()), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return null;
        }
        int colon = decoded.indexOf(':');
        if (colon < 0) {
            return null;
        }
        return decoded.substring(0, colon).strip().toLowerCase(Locale.ROOT);
    }

    private static boolean loggedIn() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
