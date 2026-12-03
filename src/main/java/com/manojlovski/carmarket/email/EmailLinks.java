package com.manojlovski.carmarket.email;

import com.manojlovski.carmarket.web.PublicUrl;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

// The addresses in emails. They start with PUBLIC_URL and never with what a request says its host is:
// otherwise someone could ask for a password email with a forged Host header and the real owner would get a
// working link to someone else's site. Without PUBLIC_URL (only possible while emails go to the log) they
// point at this app on localhost.
@Component
@RequiredArgsConstructor
public class EmailLinks {

    private final PublicUrl publicUrl;
    private final Environment environment;

    public String verifyEmail(String token) {
        return base() + "/verify-email?token=" + encode(token);
    }

    public String resetPassword(String token) {
        return base() + "/reset-password?token=" + encode(token);
    }

    public String forgotPassword() {
        return base() + "/forgot-password";
    }

    private String base() {
        return publicUrl.configured().orElseGet(() -> "http://localhost:"
                + environment.getProperty("local.server.port", environment.getProperty("server.port", "8080")));
    }

    private static String encode(String token) {
        return URLEncoder.encode(token, StandardCharsets.UTF_8);
    }
}
