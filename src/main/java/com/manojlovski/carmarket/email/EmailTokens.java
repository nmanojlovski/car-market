package com.manojlovski.carmarket.email;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

// The secret in each emailed link. The link carries the token itself; the database keeps only its SHA-256
// hash, so a copy of the database can't be used to confirm emails or set passwords.
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class EmailTokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    // 32 random bytes (256 bits), written so they fit in a link without escaping: 43 characters
    public static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // 64 hexadecimal characters
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java has SHA-256", e);
        }
    }
}
