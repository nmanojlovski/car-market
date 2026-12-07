package com.manojlovski.carmarket.config.security;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpMethod;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class SecurityPatterns {
    // Signing up, and the three things people do from a link in an email, which they may open logged out
    public static final String[] ACCOUNT = { "/api/accounts", "/api/accounts/verify-email",
            "/api/accounts/forgot-password", "/api/accounts/reset-password" };
    // Logging in on the web page, and out (which works even when the login has already ended)
    public static final String[] LOGIN = { "/api/auth/login", "/api/auth/logout" };
    // Removing listings, blocking users and the numbers for the admin page: admins only
    public static final String[] ADMIN = { "/api/admin/**" };
    // Anyone may look at cars, one seller at a time (and a company's logo), and photos; changing anything still
    // needs a login. Only /api/customers/{id} is public, not the list of all sellers, so nobody can collect every
    // seller's phone number in one request.
    public static final String[] PUBLIC_READ = { "/api/cars/**", "/api/customers/*", "/api/customers/*/logo",
            "/api/photos/**" };
    public static final String[] ALL = { "/**" };

    // Every GET outside the API is the web page: its files (/assets/...), its pages (/, /cars/..., /admin...),
    // sitemap.xml and robots.txt. The page holds no data; it logs in against the API itself. /actuator stays
    // behind a login.
    public static boolean isWebPage(HttpServletRequest request) {
        boolean reading = HttpMethod.GET.matches(request.getMethod()) || HttpMethod.HEAD.matches(request.getMethod());
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return reading && !path.startsWith("/api/") && !path.equals("/api")
                && !path.startsWith("/actuator/") && !path.equals("/actuator");
    }

}
