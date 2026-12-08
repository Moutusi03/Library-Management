package com.example.library_management.controller;

import com.example.library_management.domain.Role;
import com.example.library_management.dto.profile.ProfileResponse;
import com.example.library_management.dto.profile.UpdateUserRoleRequest;
import com.example.library_management.dto.profile.UpdateUserStatusRequest;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.ProfileService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final ProfileService profileService;

    public AdminUserController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Page<ProfileResponse> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "fullName") Pageable pageable
    ) {
        return profileService.listUsers(role, search, pageable);
    }

    @GetMapping("/{id}")
    public ProfileResponse getUser(@PathVariable UUID id) {
        return profileService.getUserById(id);
    }

    @PatchMapping("/{id}/role")
    public ProfileResponse updateUserRole(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody UpdateUserRoleRequest request
    ) {
        return profileService.updateUserRole(admin.id(), id, request.role());
    }

    @PatchMapping("/{id}/status")
    public ProfileResponse updateUserStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser admin,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return profileService.updateUserStatus(admin.id(), id, request.active());
    }
}
