package com.example.library_management.service;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BookRequestStatus;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.dto.request.BookRequestResponse;
import com.example.library_management.dto.request.CreateBookRequestDto;
import com.example.library_management.exception.ConflictException;
import com.example.library_management.exception.ForbiddenOperationException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.notification.NotificationDispatcher;
import com.example.library_management.notification.NotificationMessage;
import com.example.library_management.policy.BorrowingPolicyResolver;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.ProfileRepository;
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
public class BookRequestService {

    private static final Set<BorrowStatus> ACTIVE_LOAN_STATUSES =
            EnumSet.of(BorrowStatus.ISSUED, BorrowStatus.RETURN_REQUESTED);

    private final BookRequestRepository bookRequestRepository;
    private final BookRepository bookRepository;
    private final ProfileRepository profileRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final BorrowingPolicyResolver borrowingPolicyResolver;
    private final NotificationDispatcher notificationDispatcher;
    private final AuditLogService auditLogService;

    public BookRequestService(
            BookRequestRepository bookRequestRepository,
            BookRepository bookRepository,
            ProfileRepository profileRepository,
            BorrowRecordRepository borrowRecordRepository,
            SystemSettingRepository systemSettingRepository,
            BorrowingPolicyResolver borrowingPolicyResolver,
            NotificationDispatcher notificationDispatcher,
            AuditLogService auditLogService
    ) {
        this.bookRequestRepository = bookRequestRepository;
        this.bookRepository = bookRepository;
        this.profileRepository = profileRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.borrowingPolicyResolver = borrowingPolicyResolver;
        this.notificationDispatcher = notificationDispatcher;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public BookRequestResponse createRequest(UUID studentId, CreateBookRequestDto dto) {
        Profile student = profileRepository.findByIdForUpdate(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found: " + studentId));
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenOperationException("Only students can create borrow requests");
        }

        Book book = bookRepository.findWithCategoryById(dto.bookId())
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + dto.bookId()));

        if (bookRequestRepository.existsByStudentIdAndBookIdAndStatus(
                studentId, book.getId(), BookRequestStatus.PENDING)) {
            throw new ConflictException("You already have a pending request for this book");
        }

        long activeLoanCount = borrowRecordRepository.countByStudentIdAndStatusIn(studentId, ACTIVE_LOAN_STATUSES);
        SystemSetting settings = systemSettingRepository.findById(SystemSetting.SINGLETON_ID).orElse(null);

        borrowingPolicyResolver.resolve(book, student)
                .validateEligibility(student, book, activeLoanCount, settings);

        BookRequest saved = bookRequestRepository.save(
                new BookRequest(student, book, trimToNull(dto.notes()))
        );

        auditLogService.record(studentId, "BOOK_REQUEST_CREATED", "BOOK_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                student,
                "BOOK_REQUEST_SUBMITTED",
                "Borrow request submitted",
                "Your request for \"" + book.getTitle() + "\" has been submitted for review.",
                "BOOK_REQUEST",
                saved.getId()
        ));
        return BookRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<BookRequestResponse> getMyRequests(UUID studentId, BookRequestStatus status, Pageable pageable) {
        return bookRequestRepository.findByStudent(studentId, status, pageable)
                .map(BookRequestResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<BookRequestResponse> searchRequests(
            BookRequestStatus status,
            UUID studentId,
            Long bookId,
            Pageable pageable
    ) {
        return bookRequestRepository.searchRequests(status, studentId, bookId, pageable)
                .map(BookRequestResponse::from);
    }

    @Transactional(readOnly = true)
    public BookRequestResponse getById(Long id, UUID callerId, Role callerRole) {
        BookRequest request = bookRequestRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book request not found: " + id));
        if (callerRole == Role.STUDENT && !request.getStudent().getId().equals(callerId)) {
            throw new ForbiddenOperationException("You can only view your own book requests");
        }
        return BookRequestResponse.from(request);
    }

    @Transactional
    public BookRequestResponse cancelRequest(UUID studentId, Long id) {
        BookRequest request = bookRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book request not found: " + id));

        if (!request.getStudent().getId().equals(studentId)) {
            throw new ForbiddenOperationException("You can only cancel your own book requests");
        }

        request.cancel(studentId);
        BookRequest saved = bookRequestRepository.save(request);

        auditLogService.record(studentId, "BOOK_REQUEST_CANCELLED", "BOOK_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                saved.getStudent(),
                "BOOK_REQUEST_CANCELLED",
                "Borrow request cancelled",
                "Your request for \"" + saved.getBook().getTitle() + "\" was cancelled.",
                "BOOK_REQUEST",
                saved.getId()
        ));
        return BookRequestResponse.from(saved);
    }

    @Transactional
    public BookRequestResponse approveRequest(UUID reviewerId, Long id) {
        BookRequest request = bookRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book request not found: " + id));
        Profile reviewer = profileRepository.findById(reviewerId)
                .orElseThrow(() -> new ResourceNotFoundException("Reviewer profile not found: " + reviewerId));

        Profile student = request.getStudent();
        Book book = request.getBook();
        long activeLoanCount = borrowRecordRepository.countByStudentIdAndStatusIn(
                student.getId(), ACTIVE_LOAN_STATUSES);
        SystemSetting settings = systemSettingRepository.findById(SystemSetting.SINGLETON_ID).orElse(null);

        borrowingPolicyResolver.resolve(book, student)
                .validateEligibility(student, book, activeLoanCount, settings);

        request.approve(reviewer, Instant.now());
        BookRequest saved = bookRequestRepository.save(request);

        auditLogService.record(reviewerId, "BOOK_REQUEST_APPROVED", "BOOK_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                student,
                "BOOK_REQUEST_APPROVED",
                "Borrow request approved",
                "Your request for \"" + book.getTitle() + "\" has been approved. Visit the desk to collect it.",
                "BOOK_REQUEST",
                saved.getId()
        ));
        return BookRequestResponse.from(saved);
    }

    @Transactional
    public BookRequestResponse rejectRequest(UUID reviewerId, Long id, String reason) {
        BookRequest request = bookRequestRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book request not found: " + id));
        Profile reviewer = profileRepository.findById(reviewerId)
                .orElseThrow(() -> new ResourceNotFoundException("Reviewer profile not found: " + reviewerId));

        String trimmedReason = reason.trim();
        request.reject(reviewer, trimmedReason, Instant.now());
        BookRequest saved = bookRequestRepository.save(request);

        auditLogService.record(reviewerId, "BOOK_REQUEST_REJECTED", "BOOK_REQUEST", saved.getId().toString(), null);
        notificationDispatcher.dispatchAll(new NotificationMessage(
                saved.getStudent(),
                "BOOK_REQUEST_REJECTED",
                "Borrow request rejected",
                "Your request for \"" + saved.getBook().getTitle() + "\" was rejected: " + trimmedReason,
                "BOOK_REQUEST",
                saved.getId()
        ));
        return BookRequestResponse.from(saved);
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
