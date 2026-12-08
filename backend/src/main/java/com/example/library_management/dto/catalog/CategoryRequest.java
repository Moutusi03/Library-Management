package com.example.library_management.dto.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name must be at most 100 characters")
        String name,

        @Size(max = 120, message = "slug must be at most 120 characters")
        String slug,

        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description
) {
}
