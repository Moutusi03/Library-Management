package com.example.library_management.dto.profile;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import java.time.Instant;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String email,
        String fullName,
        String studentId,
        String department,
        String phone,
        Role role,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
    public static ProfileResponse from(Profile profile) {
        return new ProfileResponse(
                profile.getId(),
                profile.getEmail(),
                profile.getFullName(),
                profile.getStudentId(),
                profile.getDepartment(),
                profile.getPhone(),
                profile.getRole(),
                profile.isActive(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }
}
