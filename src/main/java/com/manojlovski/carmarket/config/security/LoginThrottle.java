package com.manojlovski.carmarket.config.security;

import com.manojlovski.carmarket.config.exception.TooManyRequestsException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

// Slows down password guessing. With HTTP Basic every request is a login, so nothing else stops someone trying
// thousands of passwords. Two limits (app.limits.*):
// - wrong passwords for one username (or email) from one address: that pair has to wait;
// - wrong passwords from one address for any accounts: that address has to wait.
// A whole account is never locked for everyone, or anyone could lock out someone else (the admin, say) on
// purpose by typing their username with wrong passwords.
@Slf4j
@Component
public class LoginThrottle {

    public static final String TOO_MANY_FAILED_LOGINS = "Too many failed logins.";

    private final AttemptLimit perAccount;
    private final AttemptLimit perIp;

    public LoginThrottle(Clock clock, Limits limits) {
        perAccount = new AttemptLimit(clock, limits.loginFailuresPerAccount(), limits.loginWindow(), limits.loginBlock());
        perIp = new AttemptLimit(clock, limits.loginFailuresPerIp(), limits.loginWindow(), limits.loginBlock());
    }

    // Empty when this login may be tried now; otherwise the refusal, saying how long to wait
    public Optional<TooManyRequestsException> refusal(String ip, String login) {
        return Stream.of(perAccount.blockedFor(key(ip, login)), perIp.blockedFor(ip))
                .flatMap(Optional::stream)
                .max(Duration::compareTo)
                .map(wait -> new TooManyRequestsException(TOO_MANY_FAILED_LOGINS, wait));
    }

    public void failed(String ip, String login) {
        if (perAccount.count(key(ip, login))) {
            log.warn("Too many failed logins for {} from {}: that pair has to wait", login, ip);
        }
        if (perIp.count(ip)) {
            log.warn("Too many failed logins from {}: that address has to wait", ip);
        }
    }

    // The address's count for other accounts stays: one right password doesn't excuse guessing at others
    public void succeeded(String ip, String login) {
        perAccount.reset(key(ip, login));
    }

    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    void forgetOld() {
        perAccount.forgetOld();
        perIp.forgetOld();
    }

    // A space can't be in an address, so the two parts never run together into someone else's key
    private static String key(String ip, String login) {
        return ip + " " + login;
    }
}
