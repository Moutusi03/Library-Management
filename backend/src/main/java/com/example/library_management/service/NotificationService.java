package com.example.library_management.service;

import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.Notification;
import com.example.library_management.dto.notification.NotificationResponse;
import com.example.library_management.exception.ForbiddenOperationException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.notification.NotificationDispatcher;
import com.example.library_management.notification.NotificationMessage;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.NotificationRepository;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    public static final String TYPE_LOAN_OVERDUE = "LOAN_OVERDUE";
    private static final String REF_BORROW_RECORD = "BORROW_RECORD";
    private static final Set<BorrowStatus> ACTIVE_LOAN_STATUSES =
            EnumSet.of(BorrowStatus.ISSUED, BorrowStatus.RETURN_REQUESTED);

    private final NotificationRepository notificationRepository;
    private final BorrowRecordRepository borrowRecordRepository;
    private final NotificationDispatcher notificationDispatcher;

    public NotificationService(
            NotificationRepository notificationRepository,
            BorrowRecordRepository borrowRecordRepository,
            NotificationDispatcher notificationDispatcher
    ) {
        this.notificationRepository = notificationRepository;
        this.borrowRecordRepository = borrowRecordRepository;
        this.notificationDispatcher = notificationDispatcher;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listMyNotifications(
            UUID callerId,
            boolean unreadOnly,
            Pageable pageable
    ) {
        return notificationRepository.findByRecipient(callerId, unreadOnly, pageable)
                .map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID callerId) {
        return notificationRepository.countByRecipientIdAndReadFalse(callerId);
    }

    @Transactional
    public NotificationResponse markAsRead(UUID callerId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));

        if (!notification.getRecipient().getId().equals(callerId)) {
            throw new ForbiddenOperationException("You can only access your own notifications");
        }

        notification.markAsRead(Instant.now());
        Notification saved = notificationRepository.save(notification);
        return NotificationResponse.from(saved);
    }

    @Transactional
    public int markAllAsRead(UUID callerId) {
        return notificationRepository.markAllReadForRecipient(callerId, Instant.now());
    }

    /**
     * Generates LOAN_OVERDUE notifications for all currently overdue active loans,
     * skipping any loan that already has a LOAN_OVERDUE notification.
     */
    @Transactional
    public int generateOverdueNotifications() {
        Instant now = Instant.now();
        List<BorrowRecord> overdueLoans = borrowRecordRepository.findAllOverdueLoans(ACTIVE_LOAN_STATUSES, now);
        int dispatched = 0;

        for (BorrowRecord loan : overdueLoans) {
            UUID studentId = loan.getStudent().getId();
            boolean alreadySent = notificationRepository.existsByRecipientIdAndTypeAndReferenceTypeAndReferenceId(
                    studentId, TYPE_LOAN_OVERDUE, REF_BORROW_RECORD, loan.getId()
            );
            if (!alreadySent) {
                long days = loan.overdueDays(now);
                String daySuffix = days > 0 ? " (" + days + " day(s) overdue)" : "";
                notificationDispatcher.dispatchAll(new NotificationMessage(
                        loan.getStudent(),
                        TYPE_LOAN_OVERDUE,
                        "Book overdue",
                        "\"" + loan.getBook().getTitle() + "\" is overdue" + daySuffix + ". Please return it as soon as possible.",
                        REF_BORROW_RECORD,
                        loan.getId()
                ));
                dispatched++;
            }
        }
        return dispatched;
    }
}
