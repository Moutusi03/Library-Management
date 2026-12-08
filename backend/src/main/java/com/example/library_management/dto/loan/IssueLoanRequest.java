package com.example.library_management.dto.loan;

import jakarta.validation.constraints.NotNull;

public record IssueLoanRequest(
        @NotNull(message = "requestId is required")
        Long requestId
) {
}
