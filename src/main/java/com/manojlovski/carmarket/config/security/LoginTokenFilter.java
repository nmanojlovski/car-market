package com.manojlovski.carmarket.config.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

// Logs a request in with the web page's login cookie (see LoginTokens). Runs before HTTP Basic login (see
// SecurityConfig); a request that carries a username and password is left to that. A cookie that no longer works
// (logged out elsewhere, expired, password changed) is cleared, and the request goes on without a login.
@RequiredArgsConstructor
public class LoginTokenFilter extends OncePerRequestFilter {

    private final LoginTokens loginTokens;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = cookie(request);
        if (token == null || request.getHeader(HttpHeaders.AUTHORIZATION) != null || !fromOurPage(request)) {
            chain.doFilter(request, response);
            return;
        }

        Optional<LoginTokens.LoggedIn> loggedIn = loginTokens.use(token);
        if (loggedIn.isEmpty()) {
            response.addHeader(HttpHeaders.SET_COOKIE, loginTokens.clearedCookie().toString());
        } else {
            LoginTokens.LoggedIn login = loggedIn.get();
            UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken.authenticated(
                    login.user(), null, login.user().getAuthorities());
            authentication.setDetails(new LoginTokens.Details(login.tokenId()));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
            if (login.remember() && login.renewed()) {
                response.addHeader(HttpHeaders.SET_COOKIE, loginTokens.cookie(token, true).toString());
            }
        }
        chain.doFilter(request, response);
    }

    private static String cookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (LoginTokens.COOKIE.equals(cookie.getName()) && !cookie.getValue().isEmpty()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    // A request that changes something only counts its cookie when it comes from our own page, which marks every
    // call with X-Requested-With. Another site can't add that header without the browser first asking this server,
    // which never says yes, so it can't act in a logged-in visitor's name. Reading needs no such mark.
    private static boolean fromOurPage(HttpServletRequest request) {
        String method = request.getMethod();
        return HttpMethod.GET.matches(method) || HttpMethod.HEAD.matches(method)
                || "XMLHttpRequest".equals(request.getHeader("X-Requested-With"));
    }
}
