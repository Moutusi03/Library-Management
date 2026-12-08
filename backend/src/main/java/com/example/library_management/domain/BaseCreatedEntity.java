package com.example.library_management.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import java.time.Instant;
import lombok.Getter;

/**
 * Shared mapped superclass providing an immutable UTC creation timestamp.
 */
@MappedSuperclass
@Getter
public abstract class BaseCreatedEntity {

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void initializeCreatedAt() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        onPrePersist();
    }

    /**
     * Hook for subclasses to initialize additional persistence fields before insert.
     */
    protected void onPrePersist() {
    }
}
