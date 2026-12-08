package com.example.library_management.service;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.Category;
import com.example.library_management.domain.Role;
import com.example.library_management.dto.catalog.BookCreateRequest;
import com.example.library_management.dto.catalog.BookResponse;
import com.example.library_management.dto.catalog.BookUpdateRequest;
import com.example.library_management.exception.ConflictException;
import com.example.library_management.exception.ResourceNotFoundException;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class BookService {

    private static final Pattern ISBN_PATTERN = Pattern.compile("^(?:\\d{9}[\\dX]|\\d{13})$");

    private final BookRepository bookRepository;
    private final CategoryService categoryService;
    private final BorrowRecordRepository borrowRecordRepository;
    private final BookRequestRepository bookRequestRepository;
    private final AuditLogService auditLogService;

    public BookService(
            BookRepository bookRepository,
            CategoryService categoryService,
            BorrowRecordRepository borrowRecordRepository,
            BookRequestRepository bookRequestRepository,
            AuditLogService auditLogService
    ) {
        this.bookRepository = bookRepository;
        this.categoryService = categoryService;
        this.borrowRecordRepository = borrowRecordRepository;
        this.bookRequestRepository = bookRequestRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public Page<BookResponse> searchCatalog(
            Role callerRole,
            Long categoryId,
            boolean availableOnly,
            boolean includeArchived,
            Boolean archived,
            String search,
            Pageable pageable
    ) {
        boolean isStaff = callerRole == Role.ADMIN || callerRole == Role.LIBRARIAN;
        boolean allowArchived = isStaff && (includeArchived || archived != null);
        Boolean archivedFilter = isStaff ? archived : Boolean.FALSE;
        return bookRepository
                .searchCatalog(allowArchived, archivedFilter, categoryId, availableOnly, trimToNull(search), pageable)
                .map(BookResponse::from);
    }

    @Transactional(readOnly = true)
    public BookResponse getById(Long id, Role callerRole) {
        Book book = findBookOrThrow(id);
        if (callerRole == Role.STUDENT && book.isArchived()) {
            throw new ResourceNotFoundException("Book not found: " + id);
        }
        return BookResponse.from(book);
    }

    @Transactional
    public BookResponse create(UUID actorId, BookCreateRequest request) {
        Category category = categoryService.findCategoryOrThrow(request.categoryId());
        String isbn = normalizeAndValidateIsbn(request.isbn());
        if (isbn != null && bookRepository.existsByIsbnIgnoreCase(isbn)) {
            throw new ConflictException("A book with this ISBN already exists: " + isbn);
        }

        Book book = new Book(
                request.title().trim(),
                request.author().trim(),
                isbn,
                category,
                request.totalCopies()
        );
        book.setPublisher(trimToNull(request.publisher()));
        book.setPublicationYear(request.publicationYear());
        book.setDescription(trimToNull(request.description()));
        book.setShelfLocation(trimToNull(request.shelfLocation()));

        Book saved = bookRepository.save(book);
        auditLogService.record(actorId, "BOOK_CREATED", "BOOK", saved.getId().toString(), null);
        return BookResponse.from(saved);
    }

    @Transactional
    public BookResponse update(UUID actorId, Long id, BookUpdateRequest request) {
        Book book = findBookOrThrow(id);
        Category category = categoryService.findCategoryOrThrow(request.categoryId());
        String isbn = normalizeAndValidateIsbn(request.isbn());
        if (isbn != null && bookRepository.existsByIsbnIgnoreCaseAndIdNot(isbn, id)) {
            throw new ConflictException("A book with this ISBN already exists: " + isbn);
        }

        book.setTitle(request.title().trim());
        book.setAuthor(request.author().trim());
        book.setIsbn(isbn);
        book.setCategory(category);
        book.setPublisher(trimToNull(request.publisher()));
        book.setPublicationYear(request.publicationYear());
        book.setDescription(trimToNull(request.description()));
        book.setShelfLocation(trimToNull(request.shelfLocation()));

        if (request.totalCopies() != null) {
            book.adjustTotalCopies(request.totalCopies());
        }

        Book saved = bookRepository.save(book);
        auditLogService.record(actorId, "BOOK_UPDATED", "BOOK", saved.getId().toString(), null);
        return BookResponse.from(saved);
    }

    @Transactional
    public BookResponse adjustStock(UUID actorId, Long id, int totalCopies) {
        Book book = findBookOrThrow(id);
        book.adjustTotalCopies(totalCopies);
        Book saved = bookRepository.save(book);
        auditLogService.record(actorId, "BOOK_STOCK_ADJUSTED", "BOOK", saved.getId().toString(), null);
        return BookResponse.from(saved);
    }

    @Transactional
    public BookResponse archive(UUID actorId, Long id) {
        Book book = findBookOrThrow(id);
        book.archive();
        Book saved = bookRepository.save(book);
        auditLogService.record(actorId, "BOOK_ARCHIVED", "BOOK", saved.getId().toString(), null);
        return BookResponse.from(saved);
    }

    @Transactional
    public BookResponse restore(UUID actorId, Long id) {
        Book book = findBookOrThrow(id);
        book.unarchive();
        Book saved = bookRepository.save(book);
        auditLogService.record(actorId, "BOOK_RESTORED", "BOOK", saved.getId().toString(), null);
        return BookResponse.from(saved);
    }

    @Transactional
    public void delete(UUID actorId, Long id) {
        Book book = findBookOrThrow(id);
        if (borrowRecordRepository.existsByBookId(id) || bookRequestRepository.existsByBookId(id)) {
            throw new ConflictException(
                    "Cannot delete a book with borrowing or request history; archive it instead"
            );
        }
        bookRepository.delete(book);
        auditLogService.record(actorId, "BOOK_DELETED", "BOOK", id.toString(), null);
    }

    private Book findBookOrThrow(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book not found: " + id));
    }

    private static String normalizeAndValidateIsbn(String rawIsbn) {
        if (!StringUtils.hasText(rawIsbn)) {
            return null;
        }
        String normalized = rawIsbn.replaceAll("[\\s-]+", "").toUpperCase(Locale.ROOT);
        if (!ISBN_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("ISBN must be a valid 10-character or 13-digit ISBN");
        }
        return normalized;
    }

    private static String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
