package com.manojlovski.carmarket.model.enums;

// Why a user or a listing is reported. OTHER needs a description saying what is wrong.
public enum ReportReason {
    // Insults, threats or other abusive behaviour
    ABUSE,
    // The listing's details are wrong or misleading
    WRONG_INFO,
    // The photos aren't of this car, or are inappropriate
    WRONG_PHOTOS,
    // Looks like a scam
    FRAUD,
    // Spam, or the same car listed more than once
    SPAM,
    // The car is already sold or no longer available
    SOLD,
    OTHER
}
