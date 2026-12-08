package com.example.library_management.controller;

import com.example.library_management.domain.BookRequestStatus;
import com.example.library_management.dto.request.BookRequestResponse;
import com.example.library_management.dto.request.CreateBookRequestDto;
import com.example.library_management.dto.request.RejectBookRequestDto;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.BookRequestService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/requests")
public class BookRequestController {

    private final BookRequestService bookRequestService;

    public BookRequestController(BookRequestService bookRequestService) {
        this.bookRequestService = bookRequestService;
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<BookRequestResponse> createRequest(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @Valid @RequestBody CreateBookRequestDto request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookRequestService.createRequest(caller.id(), request));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public Page<BookRequestResponse> getMyRequests(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @RequestParam(required = false) BookRequestStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return bookRequestService.getMyRequests(caller.id(), status, pageable);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public Page<BookRequestResponse> listRequests(
            @RequestParam(required = false) BookRequestStatus status,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) Long bookId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return bookRequestService.searchRequests(status, studentId, bookId, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public BookRequestResponse getRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return bookRequestService.getById(id, caller.id(), caller.role());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('STUDENT')")
    public BookRequestResponse cancelRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return bookRequestService.cancelRequest(caller.id(), id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookRequestResponse approveRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return bookRequestService.approveRequest(caller.id(), id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BookRequestResponse rejectRequest(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller,
            @Valid @RequestBody RejectBookRequestDto request
    ) {
        return bookRequestService.rejectRequest(caller.id(), id, request.reason());
    }
}
