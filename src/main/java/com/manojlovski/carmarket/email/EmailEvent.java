package com.manojlovski.carmarket.email;

// An email to send once the change behind it is saved. token is the link's secret (null for PASSWORD_CHANGED);
// language is "mk", "en" or "sq", from the request that caused the email.
public record EmailEvent(Kind kind, String to, String username, String token, String language) {

    public enum Kind {
        VERIFY_EMAIL,
        RESET_PASSWORD,
        PASSWORD_CHANGED
    }
}
