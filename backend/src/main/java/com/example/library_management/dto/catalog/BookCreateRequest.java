package com.example.library_management.dto.catalog;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookCreateRequest(
        @NotBlank(message = "title is required")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @NotBlank(message = "author is required")
        @Size(max = 200, message = "author must be at most 200 characters")
        String author,

        @Size(max = 20, message = "isbn must be at most 20 characters")
        String isbn,

        @NotNull(message = "categoryId is required")
        Long categoryId,

        @Size(max = 150, message = "publisher must be at most 150 characters")
        String publisher,

        @Min(value = 1400, message = "publicationYear must be at least 1400")
        @Max(value = 2100, message = "publicationYear must be at most 2100")
        Integer publicationYear,

        String description,

        @Size(max = 80, message = "shelfLocation must be at most 80 characters")
        String shelfLocation,

        @NotNull(message = "totalCopies is required")
        @Min(value = 0, message = "totalCopies cannot be negative")
        Integer totalCopies
) {
}
