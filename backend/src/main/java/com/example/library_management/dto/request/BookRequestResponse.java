package com.example.library_management.dto.request;

import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BookRequestStatus;
import java.time.Instant;
import java.util.UUID;

public record BookRequestResponse(
        Long id,
        UUID studentId,
        String studentName,
        String studentEmail,
        String studentNumber,
        Long bookId,
        String bookTitle,
        String bookAuthor,
        String bookIsbn,
        String categoryName,
        BookRequestStatus status,
        String notes,
        UUID reviewedById,
        String reviewedByName,
        Instant reviewedAt,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt
) {
    public static BookRequestResponse from(BookRequest request) {
        return new BookRequestResponse(
                request.getId(),
                request.getStudent().getId(),
                request.getStudent().getFullName(),
                request.getStudent().getEmail(),
                request.getStudent().getStudentId(),
                request.getBook().getId(),
                request.getBook().getTitle(),
                request.getBook().getAuthor(),
                request.getBook().getIsbn(),
                request.getBook().getCategory().getName(),
                request.getStatus(),
                request.getNotes(),
                request.getReviewedBy() != null ? request.getReviewedBy().getId() : null,
                request.getReviewedBy() != null ? request.getReviewedBy().getFullName() : null,
                request.getReviewedAt(),
                request.getRejectionReason(),
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
