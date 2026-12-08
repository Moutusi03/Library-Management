package com.example.library_management.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookRequestDto(
        @NotNull(message = "bookId is required")
        Long bookId,

        @Size(max = 1000, message = "notes must be at most 1000 characters")
        String notes
) {
}
