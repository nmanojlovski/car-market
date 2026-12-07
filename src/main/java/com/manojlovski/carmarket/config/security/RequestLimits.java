package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.config.exception.TooManyRequestsException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

// Limits for each address on the two forms anyone can send without logging in and that cost something: signing
// up (a new account and an email) and "forgot password" (an email). Against scripts that make accounts in bulk
// or fill inboxes. The limits on each account's emails (AccountEmailServiceImpl) still apply on top.
@Component
public class RequestLimits {

    public static final String TOO_MANY_SIGNUPS = "Too many new accounts from this address.";
    public static final String TOO_MANY_FORGOT_PASSWORDS = "Too many password requests from this address.";

    private static final Duration HOUR = Duration.ofHours(1);

    private final AttemptLimit signups;
    private final AttemptLimit forgotPasswords;

    public RequestLimits(Clock clock, Limits limits) {
        signups = new AttemptLimit(clock, limits.signupsPerIpPerHour(), HOUR, HOUR);
        forgotPasswords = new AttemptLimit(clock, limits.forgotPasswordsPerIpPerHour(), HOUR, HOUR);
    }

    public void requireSignupAllowed(String ip) {
        signups.blockedFor(ip).ifPresent(wait -> {
            throw new TooManyRequestsException(TOO_MANY_SIGNUPS, wait);
        });
    }

    // Only accounts actually made count, so a few tries at a free username don't use up the hour
    public void countSignup(String ip) {
        signups.count(ip);
    }

    // Every request counts: the answer is the same whether or not an email went out
    public void countForgotPassword(String ip) {
        forgotPasswords.blockedFor(ip).ifPresent(wait -> {
            throw new TooManyRequestsException(TOO_MANY_FORGOT_PASSWORDS, wait);
        });
        forgotPasswords.count(ip);
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    void forgetOld() {
        signups.forgetOld();
        forgotPasswords.forgetOld();
    }
}
