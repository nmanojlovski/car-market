package com.manojlovski.carmarket.config.security.context;

public interface SecurityContext {

    Principal getPrincipal();

    // Whether the request comes from a logged-in admin. False for visitors who aren't logged in.
    boolean isAdmin();

}
