package com.manojlovski.carmarket.config.validation;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// What a new password needs: at least 10 characters, an uppercase letter, a lowercase letter and a digit. The
// sign-up, settings and new-password pages check the same while it is typed (frontend/src/password.js), so
// keep the two alike. Letters of any alphabet count (Л is an uppercase letter), and characters are counted as
// Unicode code points, the way the page counts them. Logging in never checks this, so older passwords still work.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PasswordRules {

    public static final int MIN_LENGTH = 10;

    // The web page looks for this
    public static final String TOO_WEAK = "The password needs at least 10 characters, an uppercase letter, "
            + "a lowercase letter and a digit";

    public static boolean isStrong(String password) {
        return password.codePointCount(0, password.length()) >= MIN_LENGTH
                && password.codePoints().anyMatch(Character::isUpperCase)
                && password.codePoints().anyMatch(Character::isLowerCase)
                && password.codePoints().anyMatch(Character::isDigit);
    }

    // 400 with TOO_WEAK unless the password follows the rules
    public static void requireStrong(String password) {
        if (!isStrong(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, TOO_WEAK);
        }
    }
}
