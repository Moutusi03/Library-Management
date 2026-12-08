package com.example.library_management.repository;

import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BookRequestStatus;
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

public interface BookRequestRepository extends JpaRepository<BookRequest, Long> {

    boolean existsByBookId(Long bookId);

    boolean existsByStudentIdAndBookIdAndStatus(UUID studentId, Long bookId, BookRequestStatus status);

    @EntityGraph(attributePaths = {"student", "book", "book.category", "reviewedBy"})
    Optional<BookRequest> findWithDetailsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM BookRequest r WHERE r.id = :id")
    Optional<BookRequest> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"student", "book", "book.category", "reviewedBy"})
    @Query("""
            SELECT r FROM BookRequest r
            WHERE r.student.id = :studentId
              AND (:status IS NULL OR r.status = :status)
            """)
    Page<BookRequest> findByStudent(
            @Param("studentId") UUID studentId,
            @Param("status") BookRequestStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"student", "book", "book.category", "reviewedBy"})
    @Query("""
            SELECT r FROM BookRequest r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:studentId IS NULL OR r.student.id = :studentId)
              AND (:bookId IS NULL OR r.book.id = :bookId)
            """)
    Page<BookRequest> searchRequests(
            @Param("status") BookRequestStatus status,
            @Param("studentId") UUID studentId,
            @Param("bookId") Long bookId,
            Pageable pageable
    );
}
