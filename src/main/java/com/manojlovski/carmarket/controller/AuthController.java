package com.manojlovski.carmarket.controller;

import com.manojlovski.carmarket.config.security.ClientIp;
import com.manojlovski.carmarket.config.security.LoginThrottle;
import com.manojlovski.carmarket.config.security.LoginTokens;
import com.manojlovski.carmarket.config.security.SecurityConfig;
import com.manojlovski.carmarket.config.security.context.SecurityContext;
import com.manojlovski.carmarket.config.security.user.CustomUserDetails;
import com.manojlovski.carmarket.dto.request.LoginRequest;
import com.manojlovski.carmarket.dto.response.AccountResponse;
import com.manojlovski.carmarket.service.AccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

// Logging in and out on the web page, which then stays logged in with a cookie (see LoginTokens). Other clients
// can keep sending a username and password with every request (HTTP Basic) instead.
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final String WRONG_LOGIN = "Wrong username or password";

    private final AuthenticationProvider authenticationProvider;
    private final LoginTokens loginTokens;
    private final LoginThrottle loginThrottle;
    private final ClientIp clientIp;
    private final AccountService accountService;
    private final SecurityContext securityContext;

    // The same checks as an HTTP Basic login: too many wrong passwords from this address first (429), then the
    // password, then whether the account is blocked (which only someone with the right password is told)
    @PostMapping("/login")
    public AccountResponse login(@RequestBody @Valid LoginRequest body, HttpServletRequest request,
                                 HttpServletResponse response) {
        String ip = clientIp.of(request);
        String login = body.getLogin().strip();
        // Counted like LoginThrottleFilter counts HTTP Basic logins, so both ways share one limit
        String counted = login.toLowerCase(Locale.ROOT);
        loginThrottle.refusal(ip, counted).ifPresent(refusal -> {
            throw refusal;
        });

        Authentication authentication;
        try {
            authentication = authenticationProvider.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(login, body.getPassword()));
        } catch (BadCredentialsException e) {
            loginThrottle.failed(ip, counted);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, WRONG_LOGIN);
        } catch (DisabledException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, SecurityConfig.BLOCKED_MESSAGE);
        }
        loginThrottle.succeeded(ip, counted);

        CustomUserDetails user = (CustomUserDetails) authentication.getPrincipal();
        String token = loginTokens.start(user.getAccountId(), body.isRemember());
        response.addHeader(HttpHeaders.SET_COOKIE, loginTokens.cookie(token, body.isRemember()).toString());
        SecurityContextHolder.getContext().setAuthentication(authentication);
        return accountService.getCurrentAccount();
    }

    // Ends this browser's login and clears its cookie. Fine to call when it has ended already.
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CookieValue(name = LoginTokens.COOKIE, required = false) String token,
                       HttpServletResponse response) {
        if (token != null && !token.isEmpty()) {
            loginTokens.end(token);
        }
        response.addHeader(HttpHeaders.SET_COOKIE, loginTokens.clearedCookie().toString());
    }

    // Ends the account's logins on every browser, this one included
    @PostMapping("/logout-everywhere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logoutEverywhere(HttpServletResponse response) {
        loginTokens.endAll(securityContext.getPrincipal().getAccountId());
        response.addHeader(HttpHeaders.SET_COOKIE, loginTokens.clearedCookie().toString());
    }
}
