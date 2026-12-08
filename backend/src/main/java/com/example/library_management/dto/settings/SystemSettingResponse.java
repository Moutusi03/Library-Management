package com.example.library_management.dto.settings;

import com.example.library_management.domain.SystemSetting;
import java.time.Instant;
import java.util.UUID;

public record SystemSettingResponse(
        int defaultLoanDays,
        int maxActiveLoansPerStudent,
        boolean allowSelfRegistration,
        UUID updatedById,
        String updatedByName,
        Instant updatedAt
) {
    public static SystemSettingResponse from(SystemSetting setting) {
        return new SystemSettingResponse(
                setting.getDefaultLoanDays(),
                setting.getMaxActiveLoansPerStudent(),
                setting.isAllowSelfRegistration(),
                setting.getUpdatedBy() != null ? setting.getUpdatedBy().getId() : null,
                setting.getUpdatedBy() != null ? setting.getUpdatedBy().getFullName() : null,
                setting.getUpdatedAt()
        );
    }
}
