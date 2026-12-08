package com.example.library_management.repository;

import com.example.library_management.domain.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsBySlugIgnoreCase(String slug);

    boolean existsBySlugIgnoreCaseAndIdNot(String slug, Long id);

    default Page<Category> searchCategories(String search, Pageable pageable) {
        return searchCategoriesNonNull(search == null ? "" : search.trim(), pageable);
    }

    @Query("""
            SELECT c FROM Category c
            WHERE (:search = ''
                   OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(c.slug) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Category> searchCategoriesNonNull(@Param("search") String search, Pageable pageable);
}
