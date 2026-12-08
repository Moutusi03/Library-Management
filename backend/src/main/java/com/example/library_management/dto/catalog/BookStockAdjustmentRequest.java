package com.example.library_management.dto.catalog;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookStockAdjustmentRequest(
        @NotNull(message = "totalCopies is required")
        @Min(value = 0, message = "totalCopies cannot be negative")
        Integer totalCopies
) {
}
