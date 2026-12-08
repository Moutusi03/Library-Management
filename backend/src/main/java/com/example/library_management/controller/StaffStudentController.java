package com.example.library_management.controller;

import com.example.library_management.dto.profile.ProfileResponse;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.ProfileService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/staff/students")
@PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
public class StaffStudentController {

    private final ProfileService profileService;

    public StaffStudentController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public Page<ProfileResponse> listStudents(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "fullName") Pageable pageable
    ) {
        return profileService.listStudents(search, pageable);
    }

    @GetMapping("/{id}")
    public ProfileResponse getStudent(
            @PathVariable UUID id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return profileService.getStudentById(id, caller.role());
    }
}
