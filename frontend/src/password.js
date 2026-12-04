// The rules for a new password, the same as the server's (PasswordRules.java), so keep the two alike: at
// least 10 characters, an uppercase letter, a lowercase letter and a digit. Letters of any alphabet count, and
// characters are counted as Unicode code points, as the server counts them.
export const MIN_PASSWORD_LENGTH = 10;

// BCrypt takes at most 72 bytes, and a Cyrillic letter takes 2 (the server refuses more)
const MAX_PASSWORD_BYTES = 72;

export function checkPassword(password) {
    return {
        missingCharacters: Math.max(0, MIN_PASSWORD_LENGTH - [...password].length),
        upper: /\p{Uppercase}/u.test(password),
        lower: /\p{Lowercase}/u.test(password),
        digit: /\p{Nd}/u.test(password),
        tooLong: new TextEncoder().encode(password).length > MAX_PASSWORD_BYTES,
    };
}

// The translation key of what is wrong with a new password and its repeat, or null when both are fine
export function passwordProblem(password, repeat) {
    const check = checkPassword(password);
    if (check.tooLong) {
        return 'password.tooLong';
    }
    if (check.missingCharacters > 0 || !check.upper || !check.lower || !check.digit) {
        return 'password.notStrong';
    }
    return password === repeat ? null : 'password.mismatch';
}
