package com.example.library_management.dto.catalog;

import com.example.library_management.domain.Book;
import java.time.Instant;

public record BookResponse(
        Long id,
        String title,
        String author,
        String isbn,
        Long categoryId,
        String categoryName,
        String categorySlug,
        String publisher,
        Integer publicationYear,
        String description,
        String shelfLocation,
        int totalCopies,
        int availableCopies,
        int borrowedCopies,
        boolean archived,
        boolean borrowable,
        Instant createdAt,
        Instant updatedAt
) {
    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getCategory().getId(),
                book.getCategory().getName(),
                book.getCategory().getSlug(),
                book.getPublisher(),
                book.getPublicationYear(),
                book.getDescription(),
                book.getShelfLocation(),
                book.getTotalCopies(),
                book.getAvailableCopies(),
                book.getBorrowedCopies(),
                book.isArchived(),
                book.isBorrowable(),
                book.getCreatedAt(),
                book.getUpdatedAt()
        );
    }
}
