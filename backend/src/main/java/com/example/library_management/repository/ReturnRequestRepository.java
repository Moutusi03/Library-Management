package com.example.library_management.repository;

import com.example.library_management.domain.ReturnRequest;
import com.example.library_management.domain.ReturnRequestStatus;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {

    boolean existsByBorrowRecordIdAndStatus(Long borrowRecordId, ReturnRequestStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT rr FROM ReturnRequest rr
            WHERE rr.borrowRecord.id = :borrowRecordId
              AND rr.status = com.example.library_management.domain.ReturnRequestStatus.PENDING
            """)
    Optional<ReturnRequest> findPendingByBorrowRecordIdForUpdate(@Param("borrowRecordId") Long borrowRecordId);

    @EntityGraph(attributePaths = {"borrowRecord", "borrowRecord.book", "borrowRecord.book.category", "requestedBy", "confirmedBy"})
    @Query("""
            SELECT rr FROM ReturnRequest rr
            WHERE rr.requestedBy.id = :studentId
              AND (:status IS NULL OR rr.status = :status)
            """)
    Page<ReturnRequest> findByStudent(
            @Param("studentId") UUID studentId,
            @Param("status") ReturnRequestStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"borrowRecord", "borrowRecord.book", "borrowRecord.book.category", "requestedBy", "confirmedBy"})
    @Query("""
            SELECT rr FROM ReturnRequest rr
            WHERE (:status IS NULL OR rr.status = :status)
              AND (:studentId IS NULL OR rr.requestedBy.id = :studentId)
              AND (:borrowRecordId IS NULL OR rr.borrowRecord.id = :borrowRecordId)
            """)
    Page<ReturnRequest> searchReturnRequests(
            @Param("status") ReturnRequestStatus status,
            @Param("studentId") UUID studentId,
            @Param("borrowRecordId") Long borrowRecordId,
            Pageable pageable
    );
}
