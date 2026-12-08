package com.example.library_management.dto.profile;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "active is required")
        Boolean active
) {
}
