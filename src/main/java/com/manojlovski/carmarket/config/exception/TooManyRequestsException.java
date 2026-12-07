package com.manojlovski.carmarket.config.exception;

import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.time.Duration;

// 429 with a Retry-After header: an address tried something too often and has to wait (see LoginThrottle and
// RequestLimits). The message ends with how long, e.g. "Try again in 15 minutes."; the web page translates it.
@Getter
public class TooManyRequestsException extends RuntimeException {

    private final Duration retryAfter;

    public TooManyRequestsException(String reason, Duration retryAfter) {
        super(reason + " Try again in " + minutes(retryAfter) + ".");
        this.retryAfter = retryAfter;
    }

    public void send(HttpServletResponse response) throws IOException {
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(1, (retryAfter.toMillis() + 999) / 1000)));
        response.sendError(HttpStatus.TOO_MANY_REQUESTS.value(), getMessage());
    }

    // Rounded up, so "1 minute" is never said when there are still 61 seconds to go
    private static String minutes(Duration wait) {
        long minutes = Math.max(1, (wait.toSeconds() + 59) / 60);
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }
}
