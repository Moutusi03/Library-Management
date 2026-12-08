package com.example.library_management.dto.profile;

import com.example.library_management.domain.Role;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "role is required")
        Role role
) {
}
