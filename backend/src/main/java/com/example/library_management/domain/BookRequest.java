package com.example.library_management.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "book_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookRequest extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Profile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookRequestStatus status = BookRequestStatus.PENDING;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private Profile reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    public BookRequest(Profile student, Book book, String notes) {
        if (student == null || book == null) {
            throw new IllegalArgumentException("Student and book are required");
        }
        this.student = student;
        this.book = book;
        this.notes = notes;
        this.status = BookRequestStatus.PENDING;
    }

    public void approve(Profile reviewer, Instant now) {
        ensurePending();
        if (reviewer == null) {
            throw new IllegalArgumentException("Reviewer is required");
        }
        this.status = BookRequestStatus.APPROVED;
        this.reviewedBy = reviewer;
        this.reviewedAt = now != null ? now : Instant.now();
    }

    public void reject(Profile reviewer, String reason, Instant now) {
        ensurePending();
        if (reviewer == null) {
            throw new IllegalArgumentException("Reviewer is required");
        }
        this.status = BookRequestStatus.REJECTED;
        this.reviewedBy = reviewer;
        this.rejectionReason = reason;
        this.reviewedAt = now != null ? now : Instant.now();
    }

    public void cancel(UUID actorId) {
        ensurePending();
        if (actorId == null || !this.student.getId().equals(actorId)) {
            throw new IllegalStateException("Only the requesting student can cancel a pending request");
        }
        this.status = BookRequestStatus.CANCELLED;
    }

    private void ensurePending() {
        if (this.status != BookRequestStatus.PENDING) {
            throw new IllegalStateException("Only PENDING requests can transition; current status: " + status);
        }
    }
}
