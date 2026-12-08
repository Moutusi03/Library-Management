package com.example.library_management.dto.profile;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMyProfileRequest(
        @NotBlank(message = "fullName is required")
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
