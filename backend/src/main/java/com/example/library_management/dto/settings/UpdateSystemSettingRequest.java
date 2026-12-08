package com.example.library_management.dto.settings;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record UpdateSystemSettingRequest(
        @NotNull(message = "defaultLoanDays is required")
        @Min(value = 1, message = "defaultLoanDays must be at least 1")
        @Max(value = 365, message = "defaultLoanDays must be at most 365")
        Integer defaultLoanDays,

        @NotNull(message = "maxActiveLoansPerStudent is required")
        @Min(value = 1, message = "maxActiveLoansPerStudent must be at least 1")
        @Max(value = 50, message = "maxActiveLoansPerStudent must be at most 50")
        Integer maxActiveLoansPerStudent,

        @NotNull(message = "allowSelfRegistration is required")
        Boolean allowSelfRegistration
) {
}
