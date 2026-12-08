package com.example.library_management.dto.loan;

import jakarta.validation.constraints.Size;

public record ReturnRequestCreateDto(
        @Size(max = 1000, message = "studentNote must be at most 1000 characters")
        String studentNote
) {
}
