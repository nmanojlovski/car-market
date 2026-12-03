package com.manojlovski.carmarket.model.enums;

import java.time.Duration;

// What a link sent by email is for, and how long it works
public enum EmailTokenPurpose {
    // As long as an unconfirmed account is kept: it is deleted when the link stops working
    VERIFY_EMAIL(Duration.ofHours(2)),
    RESET_PASSWORD(Duration.ofHours(1));

    private final Duration validFor;

    EmailTokenPurpose(Duration validFor) {
        this.validFor = validFor;
    }

    public Duration validFor() {
        return validFor;
    }
}
