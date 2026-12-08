package com.example.library_management.repository;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProfileRepository extends JpaRepository<Profile, UUID> {

    Optional<Profile> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Profile p WHERE p.id = :id")
    Optional<Profile> findByIdForUpdate(@Param("id") UUID id);

    boolean existsByStudentIdIgnoreCaseAndIdNot(String studentId, UUID id);

    boolean existsByStudentIdIgnoreCase(String studentId);

    default Page<Profile> searchProfiles(Role role, String search, Pageable pageable) {
        return searchProfilesNonNull(role, search == null ? "" : search.trim(), pageable);
    }

    @Query("""
            SELECT p FROM Profile p
            WHERE (:role IS NULL OR p.role = :role)
              AND (:search = '' OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(p.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(p.studentId, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Profile> searchProfilesNonNull(
            @Param("role") Role role,
            @Param("search") String search,
            Pageable pageable
    );
}
