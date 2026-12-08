package com.example.library_management.controller;

import com.example.library_management.dto.profile.ProfileResponse;
import com.example.library_management.dto.profile.ProvisionProfileRequest;
import com.example.library_management.dto.profile.UpdateMyProfileRequest;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

    private final ProfileService profileService;

    public MeController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping("/provision")
    public ProfileResponse provision(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody(required = false) ProvisionProfileRequest request
    ) {
        return profileService.provisionFromAuthenticatedUser(user, request);
    }

    @GetMapping
    public ProfileResponse getMyProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return profileService.getMyProfile(user.id());
    }

    @PatchMapping
    public ProfileResponse updateMyProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateMyProfileRequest request
    ) {
        return profileService.updateMyProfile(user.id(), request);
    }
}
