package com.manojlovski.carmarket.config.security;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class SecurityPatterns {
    public static final String[] ACCOUNT = { "/api/accounts" };
    // The React page built into src/main/resources/static (its scripts and styles live under /assets).
    // It holds no data; it logs in against the API itself.
    public static final String[] WEB_APP = { "/", "/index.html", "/favicon.svg", "/assets/**" };
    public static final String[] ALL = { "/**" };

}
