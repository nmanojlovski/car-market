package com.manojlovski.carmarket.config.security;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class SecurityPatterns {
    public static final String[] ACCOUNT = { "/api/accounts" };
    // Removing listings, blocking users and the numbers for the admin page: admins only
    public static final String[] ADMIN = { "/api/admin/**" };
    // Anyone may look at cars, one seller at a time, and photos; changing anything still needs a login.
    // Only /api/customers/{id} is public, not the list of all sellers, so nobody can collect every seller's
    // phone number in one request.
    public static final String[] PUBLIC_READ = { "/api/cars/**", "/api/customers/*", "/api/photos/**" };
    // The React page built into src/main/resources/static (its scripts and styles live under /assets).
    // It holds no data; it logs in against the API itself.
    public static final String[] WEB_APP = { "/", "/index.html", "/favicon.svg", "/assets/**" };
    public static final String[] ALL = { "/**" };

}
