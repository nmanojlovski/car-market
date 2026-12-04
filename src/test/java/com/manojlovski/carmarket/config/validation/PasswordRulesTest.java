package com.manojlovski.carmarket.config.validation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordRulesTest {

    @Test
    void needsTenCharactersAnUppercaseAndALowercaseLetterAndADigit() {
        assertThat(PasswordRules.isStrong("Abcdefgh12")).as("exactly 10").isTrue();
        assertThat(PasswordRules.isStrong("Abcdefg12")).as("9").isFalse();
        assertThat(PasswordRules.isStrong("abcdefgh12")).as("no uppercase letter").isFalse();
        assertThat(PasswordRules.isStrong("ABCDEFGH12")).as("no lowercase letter").isFalse();
        assertThat(PasswordRules.isStrong("Abcdefghij")).as("no digit").isFalse();
    }

    @Test
    void lettersOfAnyAlphabetCount() {
        assertThat(PasswordRules.isStrong("Лозинкало1")).isTrue();
        assertThat(PasswordRules.isStrong("лозинкало1")).as("no uppercase letter").isFalse();
    }

    @Test
    void countsCharactersAsThePageDoes() {
        // Each emoji is 2 Java chars but one character, as the page counts it
        assertThat(PasswordRules.isStrong("Aa1" + "🚗".repeat(7))).as("10 characters").isTrue();
        assertThat(PasswordRules.isStrong("Aa1" + "🚗".repeat(6))).as("9 characters, 15 chars").isFalse();
    }
}
