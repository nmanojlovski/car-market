package com.manojlovski.carmarket.dto.response;

// alreadyVerified: the email had been confirmed before this link was used (e.g. by choosing a new password)
public record VerifyEmailResponse(boolean alreadyVerified) {
}
