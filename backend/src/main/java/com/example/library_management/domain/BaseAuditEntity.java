package com.example.library_management.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PreUpdate;
import java.time.Instant;
import lombok.Getter;

/**
 * Shared mapped superclass extending {@link BaseCreatedEntity} with a UTC update timestamp.
 */
@MappedSuperclass
@Getter
public abstract class BaseAuditEntity extends BaseCreatedEntity {

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Override
    protected void onPrePersist() {
        this.updatedAt = getCreatedAt() != null ? getCreatedAt() : Instant.now();
    }

    @PreUpdate
    protected void touchUpdatedAt() {
        this.updatedAt = Instant.now();
    }
}
