package com.example.library_management.repository;

import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    boolean existsByBookId(Long bookId);

    boolean existsByRequestId(Long requestId);

    long countByStudentIdAndStatusIn(UUID studentId, Collection<BorrowStatus> statuses);

    @EntityGraph(attributePaths = {"book", "book.category", "student", "issuedBy", "returnedConfirmedBy", "request"})
    Optional<BorrowRecord> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT br FROM BorrowRecord br WHERE br.id = :id")
    Optional<BorrowRecord> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"book", "book.category", "student", "issuedBy", "returnedConfirmedBy", "request"})
    @Query("""
            SELECT br FROM BorrowRecord br
            WHERE br.student.id = :studentId
              AND (:status IS NULL OR br.status = :status)
            """)
    Page<BorrowRecord> findByStudent(
            @Param("studentId") UUID studentId,
            @Param("status") BorrowStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"book", "book.category", "student", "issuedBy", "returnedConfirmedBy", "request"})
    @Query("""
            SELECT br FROM BorrowRecord br
            WHERE (:status IS NULL OR br.status = :status)
              AND (:studentId IS NULL OR br.student.id = :studentId)
              AND (:bookId IS NULL OR br.book.id = :bookId)
            """)
    Page<BorrowRecord> searchLoans(
            @Param("status") BorrowStatus status,
            @Param("studentId") UUID studentId,
            @Param("bookId") Long bookId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"book", "book.category", "student", "issuedBy", "returnedConfirmedBy", "request"})
    @Query("""
            SELECT br FROM BorrowRecord br
            WHERE br.status IN :activeStatuses
              AND br.dueAt < :nowUtc
              AND (:studentId IS NULL OR br.student.id = :studentId)
              AND (:bookId IS NULL OR br.book.id = :bookId)
            """)
    Page<BorrowRecord> findOverdueLoans(
            @Param("activeStatuses") Collection<BorrowStatus> activeStatuses,
            @Param("nowUtc") Instant nowUtc,
            @Param("studentId") UUID studentId,
            @Param("bookId") Long bookId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"book", "student"})
    @Query("""
            SELECT br FROM BorrowRecord br
            WHERE br.status IN :activeStatuses
              AND br.dueAt < :nowUtc
            """)
    List<BorrowRecord> findAllOverdueLoans(
            @Param("activeStatuses") Collection<BorrowStatus> activeStatuses,
            @Param("nowUtc") Instant nowUtc
    );
}
