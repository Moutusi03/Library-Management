package com.example.library_management.dto.loan;

import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import java.time.Instant;
import java.util.UUID;

public record BorrowRecordResponse(
        Long id,
        Long requestId,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        String bookIsbn,
        String categoryName,
        UUID studentId,
        String studentName,
        String studentEmail,
        String studentNumber,
        UUID issuedById,
        String issuedByName,
        BorrowStatus status,
        Instant issuedAt,
        Instant dueAt,
        Instant returnedAt,
        UUID returnedConfirmedById,
        String returnedConfirmedByName,
        boolean overdue,
        long overdueDays,
        Instant createdAt,
        Instant updatedAt
) {
    public static BorrowRecordResponse from(BorrowRecord record, Instant nowUtc) {
        return new BorrowRecordResponse(
                record.getId(),
                record.getRequest() != null ? record.getRequest().getId() : null,
                record.getBook().getId(),
                record.getBook().getTitle(),
                record.getBook().getAuthor(),
                record.getBook().getIsbn(),
                record.getBook().getCategory().getName(),
                record.getStudent().getId(),
                record.getStudent().getFullName(),
                record.getStudent().getEmail(),
                record.getStudent().getStudentId(),
                record.getIssuedBy().getId(),
                record.getIssuedBy().getFullName(),
                record.getStatus(),
                record.getIssuedAt(),
                record.getDueAt(),
                record.getReturnedAt(),
                record.getReturnedConfirmedBy() != null ? record.getReturnedConfirmedBy().getId() : null,
                record.getReturnedConfirmedBy() != null ? record.getReturnedConfirmedBy().getFullName() : null,
                record.isOverdue(nowUtc),
                record.overdueDays(nowUtc),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }
}
