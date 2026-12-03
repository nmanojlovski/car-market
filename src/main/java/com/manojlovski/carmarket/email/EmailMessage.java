package com.manojlovski.carmarket.email;

// One email, as plain text and as simple HTML (mail apps show whichever they prefer)
public record EmailMessage(String to, String subject, String text, String html) {
}
