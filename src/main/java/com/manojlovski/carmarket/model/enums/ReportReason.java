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
    OTHER,
    // Made by the photo check (PhotoChecks), never by a user: a new photo or logo the admins should look at
    PHOTO_CHECK,
    // Made by the photo check too: a new photo or logo it turned away, so the admins see who tries
    PHOTO_REFUSED
}
