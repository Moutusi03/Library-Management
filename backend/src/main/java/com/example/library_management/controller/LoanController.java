package com.example.library_management.controller;

import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.dto.loan.BorrowRecordResponse;
import com.example.library_management.dto.loan.IssueLoanRequest;
import com.example.library_management.dto.loan.RejectReturnRequestDto;
import com.example.library_management.dto.loan.ReturnRequestCreateDto;
import com.example.library_management.dto.loan.ReturnRequestResponse;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.LoanService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ResponseEntity<BorrowRecordResponse> issueLoan(
            @AuthenticationPrincipal AuthenticatedUser issuer,
            @Valid @RequestBody IssueLoanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(loanService.issueBook(issuer.id(), request.requestId()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public Page<BorrowRecordResponse> getMyLoans(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @RequestParam(required = false) BorrowStatus status,
            @PageableDefault(size = 20, sort = "issuedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return loanService.getMyLoans(caller.id(), status, pageable);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public Page<BorrowRecordResponse> listLoans(
            @RequestParam(required = false) BorrowStatus status,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) Long bookId,
            @PageableDefault(size = 20, sort = "issuedAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return loanService.searchLoans(status, studentId, bookId, pageable);
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public Page<BorrowRecordResponse> listOverdueLoans(
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) Long bookId,
            @PageableDefault(size = 20, sort = "dueAt", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return loanService.getOverdueLoans(studentId, bookId, pageable);
    }

    @GetMapping("/my/overdue")
    @PreAuthorize("hasRole('STUDENT')")
    public Page<BorrowRecordResponse> getMyOverdueLoans(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @PageableDefault(size = 20, sort = "dueAt", direction = Sort.Direction.ASC) Pageable pageable
    ) {
        return loanService.getMyOverdueLoans(caller.id(), pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN', 'STUDENT')")
    public BorrowRecordResponse getLoan(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller
    ) {
        return loanService.getById(id, caller.id(), caller.role());
    }

    @PostMapping("/{id}/return-request")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ReturnRequestResponse> requestReturn(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser caller,
            @Valid @RequestBody(required = false) ReturnRequestCreateDto request
    ) {
        String note = request != null ? request.studentNote() : null;
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(loanService.requestReturn(caller.id(), id, note));
    }

    @PostMapping("/{id}/confirm-return")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public BorrowRecordResponse confirmReturn(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser staff
    ) {
        return loanService.confirmReturn(staff.id(), id);
    }

    @PostMapping("/{id}/reject-return")
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public ReturnRequestResponse rejectReturn(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser staff,
            @Valid @RequestBody RejectReturnRequestDto request
    ) {
        return loanService.rejectReturnRequest(staff.id(), id, request.reason());
    }
}
