package com.example.library_management.domain;

/**
 * Authoritative application roles stored in {@code profiles.role}.
 */
public enum Role {
    ADMIN,
    LIBRARIAN,
    STUDENT;

    public String asAuthority() {
        return "ROLE_" + name();
    }
}
