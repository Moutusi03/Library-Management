package com.example.library_management.controller;

import com.example.library_management.dto.settings.SystemSettingResponse;
import com.example.library_management.dto.settings.UpdateSystemSettingRequest;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.SystemSettingService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/settings")
public class SystemSettingController {

    private final SystemSettingService systemSettingService;

    public SystemSettingController(SystemSettingService systemSettingService) {
        this.systemSettingService = systemSettingService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public SystemSettingResponse getSettings() {
        return systemSettingService.getSettings();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SystemSettingResponse updateSettings(
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody UpdateSystemSettingRequest request
    ) {
        return systemSettingService.updateSettings(admin.id(), request);
    }
}
