package com.example.library_management.repository;

import com.example.library_management.domain.Notification;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByRecipientIdAndTypeAndReferenceTypeAndReferenceId(
            UUID recipientId,
            String type,
            String referenceType,
            Long referenceId
    );

    long countByRecipientIdAndReadFalse(UUID recipientId);

    Optional<Notification> findByIdAndRecipientId(Long id, UUID recipientId);

    @Query("""
            SELECT n FROM Notification n
            WHERE n.recipient.id = :recipientId
              AND (:unreadOnly = false OR n.read = false)
            """)
    Page<Notification> findByRecipient(
            @Param("recipientId") UUID recipientId,
            @Param("unreadOnly") boolean unreadOnly,
            Pageable pageable
    );

    @Modifying
    @Query("""
            UPDATE Notification n
            SET n.read = true, n.readAt = :now
            WHERE n.recipient.id = :recipientId
              AND n.read = false
            """)
    int markAllReadForRecipient(@Param("recipientId") UUID recipientId, @Param("now") Instant now);
}
