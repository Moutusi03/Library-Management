package com.example.library_management.service;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.dto.settings.SystemSettingResponse;
import com.example.library_management.dto.settings.UpdateSystemSettingRequest;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.repository.ProfileRepository;
import com.example.library_management.repository.SystemSettingRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemSettingService {

    private final SystemSettingRepository systemSettingRepository;
    private final ProfileRepository profileRepository;
    private final AuditLogService auditLogService;

    public SystemSettingService(
            SystemSettingRepository systemSettingRepository,
            ProfileRepository profileRepository,
            AuditLogService auditLogService
    ) {
        this.systemSettingRepository = systemSettingRepository;
        this.profileRepository = profileRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public SystemSettingResponse getSettings() {
        SystemSetting setting = systemSettingRepository.findById(SystemSetting.SINGLETON_ID)
                .orElseGet(() -> new SystemSetting(14, 3, true));
        return SystemSettingResponse.from(setting);
    }

    @Transactional
    public SystemSettingResponse updateSettings(UUID adminId, UpdateSystemSettingRequest request) {
        Profile admin = profileRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin profile not found: " + adminId));

        SystemSetting setting = systemSettingRepository.findById(SystemSetting.SINGLETON_ID)
                .orElseGet(() -> new SystemSetting(14, 3, true));

        setting.updatePolicy(
                request.defaultLoanDays(),
                request.maxActiveLoansPerStudent(),
                request.allowSelfRegistration(),
                admin,
                Instant.now()
        );

        SystemSetting saved = systemSettingRepository.save(setting);
        auditLogService.record(
                adminId,
                "SYSTEM_SETTINGS_UPDATED",
                "SYSTEM_SETTING",
                String.valueOf(SystemSetting.SINGLETON_ID),
                null
        );
        return SystemSettingResponse.from(saved);
    }
}
