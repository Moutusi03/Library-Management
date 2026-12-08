package com.example.library_management.controller;

import com.example.library_management.domain.ReturnRequestStatus;
import com.example.library_management.dto.loan.ReturnRequestResponse;
import com.example.library_management.security.AuthenticatedUser;
import com.example.library_management.service.LoanService;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/return-requests")
public class ReturnRequestController {

    private final LoanService loanService;

    public ReturnRequestController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('STUDENT')")
    public Page<ReturnRequestResponse> getMyReturnRequests(
            @AuthenticationPrincipal AuthenticatedUser caller,
            @RequestParam(required = false) ReturnRequestStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return loanService.getMyReturnRequests(caller.id(), status, pageable);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'LIBRARIAN')")
    public Page<ReturnRequestResponse> listReturnRequests(
            @RequestParam(required = false) ReturnRequestStatus status,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) Long borrowRecordId,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return loanService.searchReturnRequests(status, studentId, borrowRecordId, pageable);
    }
}
