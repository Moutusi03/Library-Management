package com.example.library_management.security;

import com.example.library_management.domain.Role;
import java.util.UUID;

/**
 * Trusted authenticated principal resolved from the verified JWT and database {@code profiles} table.
 */
public record AuthenticatedUser(
        UUID id,
        String email,
        Role role,
        boolean active,
        String metadataFullName,
        String metadataStudentId
) {
    public AuthenticatedUser(UUID id, String email, Role role, boolean active) {
        this(id, email, role, active, null, null);
    }
}
