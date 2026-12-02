package com.manojlovski.carmarket.model.enums;

// What an account may do. Everyone is a USER; ADMIN is only ever set by hand in the database (see the
// README's "Admin" section), never through the API.
public enum Role {
    USER,
    ADMIN;

    // The name Spring Security gives this role, as checked by hasRole("ADMIN")
    public String authority() {
        return "ROLE_" + name();
    }
}
