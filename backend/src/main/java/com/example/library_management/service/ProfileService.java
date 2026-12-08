package com.example.library_management.service;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.dto.profile.ProfileResponse;
import com.example.library_management.dto.profile.ProvisionProfileRequest;
import com.example.library_management.dto.profile.UpdateMyProfileRequest;
import com.example.library_management.exception.ConflictException;
import com.example.library_management.exception.ForbiddenOperationException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.repository.ProfileRepository;
import com.example.library_management.repository.SystemSettingRepository;
import com.example.library_management.security.AuthenticatedUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ProfileService {

    private final ProfileRepository profileRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final AuditLogService auditLogService;

    public ProfileService(
            ProfileRepository profileRepository,
            SystemSettingRepository systemSettingRepository,
            AuditLogService auditLogService
    ) {
        this.profileRepository = profileRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.auditLogService = auditLogService;
    }

    /**
     * Idempotently provisions a {@link Profile} for a verified Supabase Auth user.
     * Identity (UUID) and email are read strictly from the verified JWT; role is always STUDENT.
     */
    @Transactional
    public ProfileResponse provisionFromAuthenticatedUser(
            AuthenticatedUser user,
            ProvisionProfileRequest request
    ) {
        UUID userId = user.id();
        Optional<Profile> existing = profileRepository.findById(userId);
        if (existing.isPresent()) {
            return ProfileResponse.from(existing.get());
        }

        boolean selfRegistrationAllowed = systemSettingRepository.findById(SystemSetting.SINGLETON_ID)
                .map(SystemSetting::isAllowSelfRegistration)
                .orElse(true);
        if (!selfRegistrationAllowed) {
            throw new ForbiddenOperationException("Self-registration is currently disabled");
        }

        String email = user.email();
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Verified JWT does not contain an email claim");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (profileRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ConflictException("A profile with this email already exists");
        }

        String fullName = resolveFullName(request, user.metadataFullName(), normalizedEmail);
        String studentId = resolveStudentId(request, user.metadataStudentId());

        if (studentId != null && profileRepository.existsByStudentIdIgnoreCase(studentId)) {
            throw new ConflictException("Institutional/Student ID is already registered");
        }

        Profile profile = new Profile(userId, normalizedEmail, fullName, Role.STUDENT);
        profile.setStudentId(studentId);
        if (request != null) {
            profile.setDepartment(trimToNull(request.department()));
            profile.setPhone(trimToNull(request.phone()));
        }

        Profile saved = profileRepository.save(profile);
        auditLogService.record(
                saved.getId(),
                "PROFILE_PROVISIONED",
                "PROFILE",
                saved.getId().toString(),
                "{\"role\":\"STUDENT\"}"
        );
        return ProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(UUID userId) {
        Profile profile = findProfileOrThrow(userId);
        return ProfileResponse.from(profile);
    }

    @Transactional
    public ProfileResponse updateMyProfile(UUID userId, UpdateMyProfileRequest request) {
        Profile profile = findProfileOrThrow(userId);

        String trimmedStudentId = trimToNull(request.studentId());
        if (trimmedStudentId != null
                && profileRepository.existsByStudentIdIgnoreCaseAndIdNot(trimmedStudentId, userId)) {
            throw new ConflictException("Institutional/Student ID is already in use");
        }

        profile.setFullName(request.fullName().trim());
        profile.setStudentId(trimmedStudentId);
        profile.setDepartment(trimToNull(request.department()));
        profile.setPhone(trimToNull(request.phone()));

        Profile saved = profileRepository.save(profile);
        auditLogService.record(
                userId,
                "PROFILE_UPDATED",
                "PROFILE",
                saved.getId().toString(),
                null
        );
        return ProfileResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<ProfileResponse> listStudents(String search, Pageable pageable) {
        return profileRepository.searchProfiles(Role.STUDENT, trimToNull(search), pageable)
                .map(ProfileResponse::from);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getStudentById(UUID studentProfileId, Role callerRole) {
        Profile profile = findProfileOrThrow(studentProfileId);
        if (callerRole != Role.ADMIN && profile.getRole() != Role.STUDENT) {
            throw new ForbiddenOperationException("Staff may only inspect student profiles");
        }
        return ProfileResponse.from(profile);
    }

    @Transactional(readOnly = true)
    public Page<ProfileResponse> listUsers(Role roleFilter, String search, Pageable pageable) {
        return profileRepository.searchProfiles(roleFilter, trimToNull(search), pageable)
                .map(ProfileResponse::from);
    }

    @Transactional(readOnly = true)
    public ProfileResponse getUserById(UUID userId) {
        return ProfileResponse.from(findProfileOrThrow(userId));
    }

    @Transactional
    public ProfileResponse updateUserRole(UUID actorAdminId, UUID targetUserId, Role newRole) {
        if (actorAdminId.equals(targetUserId)) {
            throw new ForbiddenOperationException("Admins cannot modify their own role");
        }
        Profile target = findProfileOrThrow(targetUserId);
        Role previousRole = target.getRole();
        target.setRole(newRole);
        Profile saved = profileRepository.save(target);

        auditLogService.record(
                actorAdminId,
                "USER_ROLE_UPDATED",
                "PROFILE",
                saved.getId().toString(),
                "{\"from\":\"" + previousRole.name() + "\",\"to\":\"" + newRole.name() + "\"}"
        );
        return ProfileResponse.from(saved);
    }

    @Transactional
    public ProfileResponse updateUserStatus(UUID actorAdminId, UUID targetUserId, boolean active) {
        if (actorAdminId.equals(targetUserId)) {
            throw new ForbiddenOperationException("Admins cannot change their own active status");
        }
        Profile target = findProfileOrThrow(targetUserId);
        target.setActive(active);
        Profile saved = profileRepository.save(target);

        auditLogService.record(
                actorAdminId,
                "USER_STATUS_UPDATED",
                "PROFILE",
                saved.getId().toString(),
                "{\"active\":" + active + "}"
        );
        return ProfileResponse.from(saved);
    }

    private Profile findProfileOrThrow(UUID userId) {
        return profileRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + userId));
    }

    private static String resolveFullName(
            ProvisionProfileRequest request,
            String metaFullName,
            String email
    ) {
        if (request != null && StringUtils.hasText(request.fullName())) {
            return request.fullName().trim();
        }
        if (StringUtils.hasText(metaFullName)) {
            return metaFullName.trim();
        }
        int atIndex = email.indexOf('@');
        return atIndex > 0 ? email.substring(0, atIndex) : email;
    }

    private static String resolveStudentId(ProvisionProfileRequest request, String metaStudentId) {
        if (request != null && StringUtils.hasText(request.studentId())) {
            return request.studentId().trim();
        }
        if (StringUtils.hasText(metaStudentId)) {
            return metaStudentId.trim();
        }
        return null;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
