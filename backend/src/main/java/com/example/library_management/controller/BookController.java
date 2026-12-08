package com.example.library_management.controller;

import com.example.library_management.dto.catalog.BookCreateRequest;
import com.example.library_management.dto.catalog.BookResponse;
import com.example.library_management.dto.catalog.BookStockAdjustmentRequest;
import com.example.library_management.dto.catalog.BookUpdateRequest;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.BookService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private final BookService bookService;

    public BookController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public Page<BookResponse> searchCatalog(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(defaultValue = "false") boolean availableOnly,
            @RequestParam(defaultValue = "false") boolean includeArchived,
            @RequestParam(required = false) Boolean archived,
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20, sort = "title") Pageable pageable
    ) {
        return bookService.searchCatalog(
                caller.role(),
                categoryId,
                availableOnly,
                includeArchived,
                archived,
                search,
                pageable
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public BookResponse getBook(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return bookService.getById(id, caller.role());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BookResponse> createBook(
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody BookCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookService.create(actor.id(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookResponse updateBook(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody BookUpdateRequest request
    ) {
        return bookService.update(actor.id(), id, request);
    }

    @PatchMapping("/{id}/stock")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookResponse adjustStock(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser actor,
            @Valid @RequestBody BookStockAdjustmentRequest request
    ) {
        return bookService.adjustStock(actor.id(), id, request.totalCopies());
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookResponse archiveBook(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return bookService.archive(actor.id(), id);
    }

    @PatchMapping("/{id}/restore")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookResponse restoreBook(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        return bookService.restore(actor.id(), id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<Void> deleteBook(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser actor
    ) {
        bookService.delete(actor.id(), id);
        return ResponseEntity.noContent().build();
    }
}
