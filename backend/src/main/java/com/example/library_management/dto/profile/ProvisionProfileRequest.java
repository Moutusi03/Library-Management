package com.example.library_management.dto.profile;

import jakarta.validation.constraints.Size;

/**
 * Optional profile metadata supplied during first-login provisioning.
 * Identity (UUID) and email are always taken from the verified Supabase JWT.
 */
public record ProvisionProfileRequest(
        @Size(max = 150, message = "fullName must be at most 150 characters")
        String fullName,

        @Size(max = 50, message = "studentId must be at most 50 characters")
        String studentId,

        @Size(max = 120, message = "department must be at most 120 characters")
        String department,

        @Size(max = 30, message = "phone must be at most 30 characters")
        String phone
) {
}
