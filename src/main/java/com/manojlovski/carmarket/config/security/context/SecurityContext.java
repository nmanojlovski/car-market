package com.manojlovski.carmarket.config.security.context;

public interface SecurityContext {

    // What the API answers an unconfirmed account that tries to sell or report. The web page looks for it.
    String EMAIL_NOT_VERIFIED = "Confirm your email first";

    Principal getPrincipal();

    // Selling and reporting need a confirmed email: 403 with EMAIL_NOT_VERIFIED otherwise
    void requireVerifiedEmail();

    // Whether the request comes from a logged-in admin. False for visitors who aren't logged in.
    boolean isAdmin();

}
