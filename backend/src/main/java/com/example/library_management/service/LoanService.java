package com.example.library_management.service;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BookRequestStatus;
import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.ReturnRequest;
import com.example.library_management.domain.ReturnRequestStatus;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.dto.loan.BorrowRecordResponse;
import com.example.library_management.dto.loan.ReturnRequestResponse;
import com.example.library_management.exception.ConflictException;
import com.example.library_management.exception.ForbiddenOperationException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.notification.NotificationDispatcher;
import com.example.library_management.notification.NotificationMessage;
import com.example.library_management.policy.BorrowingPolicy;
import com.example.library_management.policy.BorrowingPolicyResolver;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.ProfileRepository;
import com.example.library_management.repository.ReturnRequestRepository;
import com.example.library_management.repository.SystemSettingRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class LoanService {

    private static final Set<BorrowStatus> ACTIVE_LOAN_STATUSES =
            EnumSet.of(BorrowStatus.ISSUED, BorrowStatus.RETURN_REQUESTED);

    private final BorrowRecordRepository borrowRecordRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final BookRequestRepository bookRequestRepository;
    private final BookRepository bookRepository;
    private final ProfileRepository profileRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final BorrowingPolicyResolver borrowingPolicyResolver;
    private final NotificationDispatcher notificationDispatcher;
    private final AuditLogService auditLogService;

    public LoanService(
            BorrowRecordRepository borrowRecordRepository,
            ReturnRequestRepository returnRequestRepository,
            BookRequestRepository bookRequestRepository,
            BookRepository bookRepository,
            ProfileRepository profileRepository,
            SystemSettingRepository systemSettingRepository,
            BorrowingPolicyResolver borrowingPolicyResolver,
            NotificationDispatcher notificationDispatcher,
            AuditLogService auditLogService
    ) {
        this.borrowRecordRepository = borrowRecordRepository;
        this.returnRequestRepository = returnRequestRepository;
        this.bookRequestRepository = bookRequestRepository;
        this.bookRepository = bookRepository;
        this.profileRepository = profileRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.borrowingPolicyResolver = borrowingPolicyResolver;
        this.notificationDispatcher = notificationDispatcher;
        this.auditLogService = auditLogService;
    }

    /**
     * Atomically issues a physical copy for an APPROVED book request in a single database transaction.
     * Lock order: BookRequest -> Student Profile -> Book.
     */
    @Transactional
    public BorrowRecordResponse issueBook(UUID issuerId, Long requestId) {
        BookRequest request = bookRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Book request not found: " + requestId));

        if (request.getStatus() != BookRequestStatus.APPROVED) {
            throw new IllegalStateException(
                    "Only APPROVED requests can be issued; current status: " + request.getStatus()
            );
        }

        if (borrowRecordRepository.existsByRequestId(requestId)) {
            throw new ConflictException("A borrow record has already been issued for request: " + requestId);
        }

        Profile student = profileRepository.findByIdForUpdate(request.getStudent().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found"));
        Book book = bookRepository.findByIdForUpdate(request.getBook().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));
        Profile issuer = profileRepository.findById(issuerId)
                .orElseThrow(() -> new ResourceNotFoundException("Issuer profile not found: " + issuerId));

        if (!issuer.isActive()) {
            throw new ForbiddenOperationException("Inactive staff accounts cannot issue books");
        }

        long activeLoanCount = borrowRecordRepository.countByStudentIdAndStatusIn(
                student.getId(), ACTIVE_LOAN_STATUSES);
        SystemSetting settings = systemSettingRepository.findById(SystemSetting.SINGLETON_ID).orElse(null);

        BorrowingPolicy policy = borrowingPolicyResolver.resolve(book, student);
        policy.validateEligibility(student, book, activeLoanCount, settings);

        book.allocateCopy();
        bookRepository.saveAndFlush(book);

        Instant issuedAt = Instant.now();
        Instant dueAt = policy.calculateDueAt(issuedAt, settings);

        BorrowRecord saved = borrowRecordRepository.save(
                BorrowRecord.issue(request, book, student, issuer, issuedAt, dueAt)
        );

        auditLogService.record(issuerId, "LOAN_ISSUED", "BORROW_RECORD", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                student,
                "LOAN_ISSUED",
                "Book issued",
                "\"" + book.getTitle() + "\" has been issued to you. Due at: " + dueAt + ".",
                "BORROW_RECORD",
                saved.getId()
        ));
        return BorrowRecordResponse.from(saved, issuedAt);
    }

    @Transactional(readOnly = true)
    public Page<BorrowRecordResponse> getMyLoans(UUID studentId, BorrowStatus status, Pageable pageable) {
        Instant now = Instant.now();
        return borrowRecordRepository.findByStudent(studentId, status, pageable)
                .map(record -> BorrowRecordResponse.from(record, now));
    }

    @Transactional(readOnly = true)
    public Page<BorrowRecordResponse> searchLoans(
            BorrowStatus status,
            UUID studentId,
            Long bookId,
            Pageable pageable
    ) {
        Instant now = Instant.now();
        return borrowRecordRepository.searchLoans(status, studentId, bookId, pageable)
                .map(record -> BorrowRecordResponse.from(record, now));
    }

    @Transactional(readOnly = true)
    public Page<BorrowRecordResponse> getOverdueLoans(
            UUID studentId,
            Long bookId,
            Pageable pageable
    ) {
        Instant now = Instant.now();
        return borrowRecordRepository.findOverdueLoans(ACTIVE_LOAN_STATUSES, now, studentId, bookId, pageable)
                .map(record -> BorrowRecordResponse.from(record, now));
    }

    @Transactional(readOnly = true)
    public Page<BorrowRecordResponse> getMyOverdueLoans(UUID studentId, Pageable pageable) {
        Instant now = Instant.now();
        return borrowRecordRepository.findOverdueLoans(ACTIVE_LOAN_STATUSES, now, studentId, null, pageable)
                .map(record -> BorrowRecordResponse.from(record, now));
    }

    @Transactional(readOnly = true)
    public BorrowRecordResponse getById(Long id, UUID callerId, Role callerRole) {
        BorrowRecord record = borrowRecordRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found: " + id));
        if (callerRole == Role.STUDENT && !record.getStudent().getId().equals(callerId)) {
            throw new ForbiddenOperationException("You can only view your own loans");
        }
        return BorrowRecordResponse.from(record, Instant.now());
    }

    /**
     * Student initiates a return request for their own active ISSUED loan.
     * Does NOT restore book stock until a librarian/admin confirms physical receipt.
     */
    @Transactional
    public ReturnRequestResponse requestReturn(UUID studentId, Long borrowRecordId, String studentNote) {
        BorrowRecord record = borrowRecordRepository.findByIdForUpdate(borrowRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found: " + borrowRecordId));

        if (!record.getStudent().getId().equals(studentId)) {
            throw new ForbiddenOperationException("You can only request return for your own loans");
        }

        if (returnRequestRepository.existsByBorrowRecordIdAndStatus(borrowRecordId, ReturnRequestStatus.PENDING)) {
            throw new ConflictException("A pending return request already exists for this loan");
        }

        record.markReturnRequested();
        borrowRecordRepository.save(record);

        ReturnRequest saved = returnRequestRepository.save(
                new ReturnRequest(record, record.getStudent(), trimToNull(studentNote))
        );

        auditLogService.record(studentId, "RETURN_REQUEST_CREATED", "RETURN_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                record.getStudent(),
                "RETURN_REQUEST_SUBMITTED",
                "Return request submitted",
                "Your return request for \"" + record.getBook().getTitle() + "\" has been submitted. Please return the book at the desk.",
                "RETURN_REQUEST",
                saved.getId()
        ));
        return ReturnRequestResponse.from(saved, Instant.now());
    }

    /**
     * Atomically confirms physical book receipt, marks the loan RETURNED, confirms any pending return request,
     * and restores one copy to Book stock.
     */
    @Transactional
    public BorrowRecordResponse confirmReturn(UUID staffId, Long borrowRecordId) {
        BorrowRecord record = borrowRecordRepository.findByIdForUpdate(borrowRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found: " + borrowRecordId));

        if (record.getStatus() == BorrowStatus.RETURNED) {
            throw new IllegalStateException("Loan is already returned");
        }

        Profile staff = profileRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found: " + staffId));
        if (!staff.isActive()) {
            throw new ForbiddenOperationException("Inactive staff accounts cannot confirm returns");
        }

        Book book = bookRepository.findByIdForUpdate(record.getBook().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found"));

        Instant now = Instant.now();

        returnRequestRepository.findPendingByBorrowRecordIdForUpdate(borrowRecordId)
                .ifPresent(rr -> {
                    rr.confirm(staff, now);
                    returnRequestRepository.save(rr);
                });

        record.confirmReturn(staff, now);
        BorrowRecord saved = borrowRecordRepository.save(record);

        book.restoreCopy();
        bookRepository.saveAndFlush(book);

        auditLogService.record(staffId, "LOAN_RETURN_CONFIRMED", "BORROW_RECORD", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                saved.getStudent(),
                "LOAN_RETURN_CONFIRMED",
                "Book return confirmed",
                "Your return of \"" + book.getTitle() + "\" has been confirmed.",
                "BORROW_RECORD",
                saved.getId()
        ));
        return BorrowRecordResponse.from(saved, now);
    }

    /**
     * Rejects/cancels a pending return request (e.g., book not physically received) and reverts the loan to ISSUED.
     */
    @Transactional
    public ReturnRequestResponse rejectReturnRequest(UUID staffId, Long borrowRecordId, String reason) {
        BorrowRecord record = borrowRecordRepository.findByIdForUpdate(borrowRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Borrow record not found: " + borrowRecordId));

        Profile staff = profileRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found: " + staffId));
        if (!staff.isActive()) {
            throw new ForbiddenOperationException("Inactive staff accounts cannot reject returns");
        }

        ReturnRequest rr = returnRequestRepository.findPendingByBorrowRecordIdForUpdate(borrowRecordId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No pending return request found for borrow record: " + borrowRecordId
                ));

        rr.cancel();
        ReturnRequest saved = returnRequestRepository.save(rr);

        record.revertReturnRequest();
        borrowRecordRepository.save(record);

        String trimmedReason = reason.trim();
        auditLogService.record(staffId, "RETURN_REQUEST_REJECTED", "RETURN_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                record.getStudent(),
                "RETURN_REQUEST_REJECTED",
                "Return request cancelled",
                "Your return request for \"" + record.getBook().getTitle() + "\" was cancelled: " + trimmedReason,
                "RETURN_REQUEST",
                saved.getId()
        ));
        return ReturnRequestResponse.from(saved, Instant.now());
    }

    @Transactional(readOnly = true)
    public Page<ReturnRequestResponse> getMyReturnRequests(
            UUID studentId,
            ReturnRequestStatus status,
            Pageable pageable
    ) {
        Instant now = Instant.now();
        return returnRequestRepository.findByStudent(studentId, status, pageable)
                .map(rr -> ReturnRequestResponse.from(rr, now));
    }

    @Transactional(readOnly = true)
    public Page<ReturnRequestResponse> searchReturnRequests(
            ReturnRequestStatus status,
            UUID studentId,
            Long borrowRecordId,
            Pageable pageable
    ) {
        Instant now = Instant.now();
        return returnRequestRepository.searchReturnRequests(status, studentId, borrowRecordId, pageable)
                .map(rr -> ReturnRequestResponse.from(rr, now));
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
