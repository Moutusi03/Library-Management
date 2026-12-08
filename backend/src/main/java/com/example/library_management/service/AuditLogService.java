package com.example.library_management.service;

import com.example.library_management.domain.AuditLog;
import com.example.library_management.domain.Profile;
import com.example.library_management.repository.AuditLogRepository;
import com.example.library_management.repository.ProfileRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ProfileRepository profileRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, ProfileRepository profileRepository) {
        this.auditLogRepository = auditLogRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public void record(UUID actorId, String action, String entityType, String entityId, String detailsJson) {
        Profile actor = actorId != null ? profileRepository.findById(actorId).orElse(null) : null;
        auditLogRepository.save(new AuditLog(actor, action, entityType, entityId, detailsJson));
    }
}
