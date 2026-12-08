package com.example.library_management.repository;

import com.example.library_management.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {

    boolean existsByCategoryId(Long categoryId);

    boolean existsByIsbnIgnoreCase(String isbn);

    boolean existsByIsbnIgnoreCaseAndIdNot(String isbn, Long id);

    @EntityGraph(attributePaths = "category")
    java.util.Optional<Book> findWithCategoryById(Long id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Book b WHERE b.id = :id")
    java.util.Optional<Book> findByIdForUpdate(@Param("id") Long id);

    default Page<Book> searchCatalog(
            boolean includeArchived,
            Boolean archivedOnly,
            Long categoryId,
            boolean availableOnly,
            String search,
            Pageable pageable
    ) {
        return searchCatalogNonNull(
                includeArchived,
                archivedOnly,
                categoryId,
                availableOnly,
                search == null ? "" : search.trim(),
                pageable
        );
    }

    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT b FROM Book b
            WHERE (:includeArchived = true OR b.archived = false)
              AND (:archivedOnly IS NULL OR b.archived = :archivedOnly)
              AND (:categoryId IS NULL OR b.category.id = :categoryId)
              AND (:availableOnly = false OR b.availableCopies > 0)
              AND (:search = ''
                   OR LOWER(b.title) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.author) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(b.isbn, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(b.category.name) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Book> searchCatalogNonNull(
            @Param("includeArchived") boolean includeArchived,
            @Param("archivedOnly") Boolean archivedOnly,
            @Param("categoryId") Long categoryId,
            @Param("availableOnly") boolean availableOnly,
            @Param("search") String search,
            Pageable pageable
    );
}
