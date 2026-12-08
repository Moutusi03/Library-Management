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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "return_requests")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ReturnRequest extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "borrow_record_id", nullable = false)
    private BorrowRecord borrowRecord;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private Profile requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReturnRequestStatus status = ReturnRequestStatus.PENDING;

    @Column(name = "student_note", columnDefinition = "TEXT")
    private String studentNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "confirmed_by")
    private Profile confirmedBy;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    public ReturnRequest(BorrowRecord borrowRecord, Profile requestedBy, String studentNote) {
        if (borrowRecord == null || requestedBy == null) {
            throw new IllegalArgumentException("BorrowRecord and requestedBy are required");
        }
        this.borrowRecord = borrowRecord;
        this.requestedBy = requestedBy;
        this.studentNote = studentNote;
        this.status = ReturnRequestStatus.PENDING;
    }

    public void confirm(Profile librarian, Instant now) {
        if (this.status != ReturnRequestStatus.PENDING) {
            throw new IllegalStateException("Only PENDING return requests can be confirmed");
        }
        if (librarian == null) {
            throw new IllegalArgumentException("Confirming librarian is required");
        }
        this.status = ReturnRequestStatus.CONFIRMED;
        this.confirmedBy = librarian;
        this.confirmedAt = now != null ? now : Instant.now();
    }

    public void cancel() {
        if (this.status != ReturnRequestStatus.PENDING) {
            throw new IllegalStateException("Only PENDING return requests can be cancelled");
        }
        this.status = ReturnRequestStatus.CANCELLED;
    }
}
