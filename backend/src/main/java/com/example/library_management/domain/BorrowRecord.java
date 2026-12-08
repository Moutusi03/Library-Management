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
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "borrow_records")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BorrowRecord extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", unique = true)
    private BookRequest request;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Profile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "issued_by", nullable = false)
    private Profile issuedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private BorrowStatus status = BorrowStatus.ISSUED;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "due_at", nullable = false)
    private Instant dueAt;

    @Column(name = "returned_at")
    private Instant returnedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "returned_confirmed_by")
    private Profile returnedConfirmedBy;

    private BorrowRecord(
            BookRequest request,
            Book book,
            Profile student,
            Profile issuedBy,
            Instant issuedAt,
            Instant dueAt
    ) {
        if (book == null || student == null || issuedBy == null) {
            throw new IllegalArgumentException("Book, student, and issuer are required");
        }
        if (issuedAt == null || dueAt == null || dueAt.isBefore(issuedAt)) {
            throw new IllegalArgumentException("dueAt must be on or after issuedAt");
        }
        this.request = request;
        this.book = book;
        this.student = student;
        this.issuedBy = issuedBy;
        this.issuedAt = issuedAt;
        this.dueAt = dueAt;
        this.status = BorrowStatus.ISSUED;
    }

    public static BorrowRecord issue(
            BookRequest request,
            Book book,
            Profile student,
            Profile issuedBy,
            Instant issuedAt,
            Instant dueAt
    ) {
        return new BorrowRecord(request, book, student, issuedBy, issuedAt, dueAt);
    }

    public void markReturnRequested() {
        if (this.status != BorrowStatus.ISSUED) {
            throw new IllegalStateException("Return can only be requested for an ISSUED loan");
        }
        this.status = BorrowStatus.RETURN_REQUESTED;
    }

    public void revertReturnRequest() {
        if (this.status != BorrowStatus.RETURN_REQUESTED) {
            throw new IllegalStateException("Only RETURN_REQUESTED loans can be reverted to ISSUED");
        }
        this.status = BorrowStatus.ISSUED;
    }

    /**
     * Marks physical return confirmed exactly once.
     */
    public void confirmReturn(Profile librarian, Instant returnedAt) {
        if (this.status == BorrowStatus.RETURNED) {
            throw new IllegalStateException("Loan is already returned");
        }
        if (librarian == null) {
            throw new IllegalArgumentException("Confirming librarian is required");
        }
        this.status = BorrowStatus.RETURNED;
        this.returnedConfirmedBy = librarian;
        this.returnedAt = returnedAt != null ? returnedAt : Instant.now();
    }

    /**
     * Calculates overdue status dynamically in UTC from dueAt and current instant.
     */
    public boolean isOverdue(Instant nowUtc) {
        if (this.status == BorrowStatus.RETURNED) {
            return false;
        }
        Instant checkTime = nowUtc != null ? nowUtc : Instant.now();
        return checkTime.isAfter(this.dueAt);
    }

    /**
     * Computes whole overdue days in UTC (0 when not overdue).
     */
    public long overdueDays(Instant nowUtc) {
        if (!isOverdue(nowUtc)) {
            return 0L;
        }
        Instant checkTime = nowUtc != null ? nowUtc : Instant.now();
        return Math.max(0L, ChronoUnit.DAYS.between(this.dueAt, checkTime));
    }
}
