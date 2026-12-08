package com.example.library_management.dto.loan;

import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.ReturnRequest;
import com.example.library_management.domain.ReturnRequestStatus;
import java.time.Instant;
import java.util.UUID;

public record ReturnRequestResponse(
        Long id,
        Long borrowRecordId,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        String bookIsbn,
        UUID requestedById,
        String requestedByName,
        String requestedByEmail,
        ReturnRequestStatus status,
        String studentNote,
        UUID confirmedById,
        String confirmedByName,
        Instant confirmedAt,
        BorrowStatus borrowStatus,
        Instant dueAt,
        boolean overdue,
        Instant createdAt,
        Instant updatedAt
) {
    public static ReturnRequestResponse from(ReturnRequest request, Instant nowUtc) {
        BorrowRecord record = request.getBorrowRecord();
        return new ReturnRequestResponse(
                request.getId(),
                record.getId(),
                record.getBook().getId(),
                record.getBook().getTitle(),
                record.getBook().getAuthor(),
                record.getBook().getIsbn(),
                request.getRequestedBy().getId(),
                request.getRequestedBy().getFullName(),
                request.getRequestedBy().getEmail(),
                request.getStatus(),
                request.getStudentNote(),
                request.getConfirmedBy() != null ? request.getConfirmedBy().getId() : null,
                request.getConfirmedBy() != null ? request.getConfirmedBy().getFullName() : null,
                request.getConfirmedAt(),
                record.getStatus(),
                record.getDueAt(),
                record.isOverdue(nowUtc),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
