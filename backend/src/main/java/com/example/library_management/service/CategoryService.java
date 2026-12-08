package com.example.library_management.service;

import com.example.library_management.domain.Category;
import com.example.library_management.dto.catalog.CategoryRequest;
import com.example.library_management.dto.catalog.CategoryResponse;
import com.example.library_management.exception.ConflictException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.CategoryRepository;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final BookRepository bookRepository;
    private final AuditLogService auditLogService;

    public CategoryService(
            CategoryRepository categoryRepository,
            BookRepository bookRepository,
            AuditLogService auditLogService
    ) {
        this.categoryRepository = categoryRepository;
        this.bookRepository = bookRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<CategoryResponse> listAll(String search, Pageable pageable) {
        return categoryRepository.searchCategories(trimToNull(search), pageable).map(CategoryResponse::from);
    }

    @Transactional(readOnly = true)
    public CategoryResponse getById(Long id) {
        return CategoryResponse.from(findCategoryOrThrow(id));
    }

    @Transactional
    public CategoryResponse create(UUID actorId, CategoryRequest request) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Category name already exists: " + name);
        }
        if (categoryRepository.existsBySlugIgnoreCase(slug)) {
            throw new ConflictException("Category slug already exists: " + slug);
        }

        Category category = new Category(name, slug, trimToNull(request.description()));
        Category saved = categoryRepository.save(category);
        auditLogService.record(actorId, "CATEGORY_CREATED", "CATEGORY", saved.getId().toString(), null);
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse update(UUID actorId, Long id, CategoryRequest request) {
        Category category = findCategoryOrThrow(id);
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Category name already exists: " + name);
        }
        if (categoryRepository.existsBySlugIgnoreCaseAndIdNot(slug, id)) {
            throw new ConflictException("Category slug already exists: " + slug);
        }

        category.setName(name);
        category.setSlug(slug);
        category.setDescription(trimToNull(request.description()));

        Category saved = categoryRepository.save(category);
        auditLogService.record(actorId, "CATEGORY_UPDATED", "CATEGORY", saved.getId().toString(), null);
        return CategoryResponse.from(saved);
    }

    @Transactional
    public void delete(UUID actorId, Long id) {
        Category category = findCategoryOrThrow(id);
        if (bookRepository.existsByCategoryId(id)) {
            throw new ConflictException("Cannot delete category with associated books");
        }
        categoryRepository.delete(category);
        auditLogService.record(actorId, "CATEGORY_DELETED", "CATEGORY", id.toString(), null);
    }

    Category findCategoryOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }

    private static String resolveSlug(String rawSlug, String name) {
        String source = StringUtils.hasText(rawSlug) ? rawSlug : name;
        String slug = source.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            throw new IllegalArgumentException("Category slug cannot be empty");
        }
        return slug;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
