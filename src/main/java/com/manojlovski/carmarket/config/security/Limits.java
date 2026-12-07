package com.manojlovski.carmarket.config.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

// How many failed logins, sign-ups and "forgot password" requests are allowed before an address has to wait
// (app.limits.* in application.properties). See LoginThrottle and RequestLimits.
@ConfigurationProperties("app.limits")
public record Limits(
        // Wrong passwords for one username or email from one address, within loginWindow
        int loginFailuresPerAccount,
        // Wrong passwords from one address for any accounts, within loginWindow
        int loginFailuresPerIp,
        Duration loginWindow,
        // How long the address (or the address and username) then has to wait
        Duration loginBlock,
        int signupsPerIpPerHour,
        int forgotPasswordsPerIpPerHour) {
}
