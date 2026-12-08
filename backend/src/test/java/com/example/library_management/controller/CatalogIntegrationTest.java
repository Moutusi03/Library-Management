package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.Category;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.repository.AuditLogRepository;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.CategoryRepository;
import com.example.library_management.repository.ProfileRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.supabase.jwt-secret=test-only-hs256-secret-key-at-least-32-bytes-long",
        "app.supabase.jwt-issuer=https://test-project.supabase.co/auth/v1",
        "app.supabase.jwt-audience=authenticated"
})
class CatalogIntegrationTest {

    private static final String TEST_SECRET = "test-only-hs256-secret-key-at-least-32-bytes-long";
    private static final String TEST_ISSUER = "https://test-project.supabase.co/auth/v1";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BorrowRecordRepository borrowRecordRepository;

    @Autowired
    private BookRequestRepository bookRequestRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private MockMvc mockMvc;

    private Profile admin;
    private Profile librarian;
    private Profile student;
    private String adminToken;
    private String librarianToken;
    private String studentToken;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        auditLogRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        profileRepository.deleteAll();

        admin = profileRepository.save(new Profile(UUID.randomUUID(), "admin@university.edu", "Admin User", Role.ADMIN));
        librarian = profileRepository.save(new Profile(UUID.randomUUID(), "librarian@university.edu", "Librarian User", Role.LIBRARIAN));
        student = profileRepository.save(new Profile(UUID.randomUUID(), "student@university.edu", "Student User", Role.STUDENT));

        adminToken = signJwt(admin.getId(), admin.getEmail());
        librarianToken = signJwt(librarian.getId(), librarian.getEmail());
        studentToken = signJwt(student.getId(), student.getEmail());
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        auditLogRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void unauthenticatedAndUnprovisionedUsersCannotAccessCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/books"))
                .andExpect(status().isUnauthorized());

        String unprovisionedToken = signJwt(UUID.randomUUID(), "unprovisioned@university.edu");
        mockMvc.perform(get("/api/v1/books")
                        .header("Authorization", "Bearer " + unprovisionedToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void categoryCrudEnforcesRbacValidationAndSafeDeletion() throws Exception {
        // Student cannot create category
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Physics\"}"))
                .andExpect(status().isForbidden());

        // Blank name rejected
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());

        // Librarian creates category with auto-generated slug
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computer Science\",\"description\":\"CS & AI\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Computer Science"))
                .andExpect(jsonPath("$.slug").value("computer-science"));

        Category cs = categoryRepository.findAll().getFirst();

        // Duplicate name rejected with 409
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"computer science\",\"slug\":\"cs-2\"}"))
                .andExpect(status().isConflict());

        // Student can list and search categories
        mockMvc.perform(get("/api/v1/categories?search=computer")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].slug").value("computer-science"));

        // Admin updates category
        mockMvc.perform(put("/api/v1/categories/" + cs.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computing & AI\",\"slug\":\"computing-ai\",\"description\":\"Updated\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Computing & AI"))
                .andExpect(jsonPath("$.slug").value("computing-ai"));

        // Associate a book -> deletion must fail with 409
        Book book = bookRepository.save(new Book("Clean Code", "Robert Martin", "9780132350884", cs, 2));
        mockMvc.perform(delete("/api/v1/categories/" + cs.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Remove book -> deletion succeeds with 204
        bookRepository.delete(book);
        mockMvc.perform(delete("/api/v1/categories/" + cs.getId())
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isNoContent());

        assertEquals(0, categoryRepository.count());
    }

    @Test
    void bookCrudEnforcesIsbnValidationDuplicatePreventionAndStockInvariants() throws Exception {
        Category cs = categoryRepository.save(new Category("Computer Science", "computer-science", null));

        // Invalid ISBN rejected
        mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Clean Architecture",
                                  "author": "Robert C. Martin",
                                  "isbn": "BAD-ISBN",
                                  "categoryId": %d,
                                  "totalCopies": 3
                                }
                                """.formatted(cs.getId())))
                .andExpect(status().isBadRequest());

        // Negative totalCopies rejected by DTO validation
        mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Clean Architecture",
                                  "author": "Robert C. Martin",
                                  "isbn": "978-0-13-449416-6",
                                  "categoryId": %d,
                                  "totalCopies": -1
                                }
                                """.formatted(cs.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.totalCopies").exists());

        // Valid creation normalizes ISBN
        mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Clean Architecture",
                                  "author": "Robert C. Martin",
                                  "isbn": "978-0-13-449416-6",
                                  "categoryId": %d,
                                  "publisher": "Pearson",
                                  "publicationYear": 2017,
                                  "shelfLocation": "CS-A1",
                                  "totalCopies": 3
                                }
                                """.formatted(cs.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isbn").value("9780134494166"))
                .andExpect(jsonPath("$.totalCopies").value(3))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.borrowedCopies").value(0))
                .andExpect(jsonPath("$.borrowable").value(true));

        // Duplicate ISBN rejected
        mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Duplicate Book",
                                  "author": "Someone",
                                  "isbn": "9780134494166",
                                  "categoryId": %d,
                                  "totalCopies": 1
                                }
                                """.formatted(cs.getId())))
                .andExpect(status().isConflict());

        Book savedBook = bookRepository.findAll().getFirst();
        savedBook.allocateCopy();
        savedBook.allocateCopy();
        bookRepository.save(savedBook); // 2 borrowed, 1 available, 3 total

        // Student cannot adjust stock
        mockMvc.perform(patch("/api/v1/books/" + savedBook.getId() + "/stock")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"totalCopies\":5}"))
                .andExpect(status().isForbidden());

        // Cannot reduce totalCopies below borrowedCopies (2)
        mockMvc.perform(patch("/api/v1/books/" + savedBook.getId() + "/stock")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"totalCopies\":1}"))
                .andExpect(status().isConflict());

        // Increasing totalCopies to 5 updates availableCopies to 3
        mockMvc.perform(patch("/api/v1/books/" + savedBook.getId() + "/stock")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"totalCopies\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCopies").value(5))
                .andExpect(jsonPath("$.availableCopies").value(3))
                .andExpect(jsonPath("$.borrowedCopies").value(2));

        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(log -> "BOOK_STOCK_ADJUSTED".equals(log.getAction())));
    }

    @Test
    void studentSeesOnlyActiveBooksAndArchivePreventsHardDeleteWhenHistoryExists() throws Exception {
        Category math = categoryRepository.save(new Category("Mathematics", "mathematics", null));
        Book activeBook = bookRepository.save(new Book("Linear Algebra", "Gilbert Strang", "9780980232776", math, 2));
        Book archivedBook = new Book("Old Calculus", "Classic Author", "9780000000001", math, 1);
        archivedBook.archive();
        archivedBook = bookRepository.save(archivedBook);

        // Student cannot see archived book even with includeArchived=true
        mockMvc.perform(get("/api/v1/books?includeArchived=true&archived=true")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Linear Algebra"));

        mockMvc.perform(get("/api/v1/books/" + archivedBook.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isNotFound());

        // Librarian can see archived books and restore them
        mockMvc.perform(get("/api/v1/books?includeArchived=true")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(patch("/api/v1/books/" + archivedBook.getId() + "/restore")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.archived").value(false));

        // Student can now read restored book
        mockMvc.perform(get("/api/v1/books/" + archivedBook.getId())
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Old Calculus"));

        // Book with borrow history cannot be hard-deleted
        activeBook.allocateCopy();
        bookRepository.save(activeBook);
        Instant now = Instant.now();
        borrowRecordRepository.save(BorrowRecord.issue(null, activeBook, student, librarian, now, now.plus(14, ChronoUnit.DAYS)));

        mockMvc.perform(delete("/api/v1/books/" + activeBook.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Book with request history cannot be hard-deleted
        bookRequestRepository.save(new BookRequest(student, archivedBook, "Need it"));
        mockMvc.perform(delete("/api/v1/books/" + archivedBook.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Book without history can be hard-deleted
        Book freshBook = bookRepository.save(new Book("Discrete Math", "Rosen", null, math, 1));
        mockMvc.perform(delete("/api/v1/books/" + freshBook.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void searchFilteringPaginationAndSortingWorkAcrossTitleAuthorIsbnAndCategory() throws Exception {
        Category cs = categoryRepository.save(new Category("Computer Science", "computer-science", null));
        Category lit = categoryRepository.save(new Category("Literature", "literature", null));

        bookRepository.save(new Book("Designing Data-Intensive Applications", "Martin Kleppmann", "9781449373320", cs, 4));
        bookRepository.save(new Book("Zero Stock Book", "Martin Kleppmann", "9780000000002", cs, 0));
        bookRepository.save(new Book("The Odyssey", "Homer", "9780140268867", lit, 2));

        // Search by category name
        mockMvc.perform(get("/api/v1/books?search=Literature")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("The Odyssey"));

        // Search by ISBN
        mockMvc.perform(get("/api/v1/books?search=9781449373320")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].author").value("Martin Kleppmann"));

        // Filter by categoryId and availableOnly=true
        mockMvc.perform(get("/api/v1/books?categoryId=" + cs.getId() + "&availableOnly=true")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Designing Data-Intensive Applications"));

        // Pagination and sorting
        mockMvc.perform(get("/api/v1/books?page=0&size=2&sort=title,desc")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].title").value("Zero Stock Book"));
    }

    private String signJwt(UUID userId, String email) throws JOSEException {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issuer(TEST_ISSUER)
                .audience("authenticated")
                .claim("email", email)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(3600)))
                .build();

        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signedJWT.sign(new MACSigner(TEST_SECRET.getBytes(StandardCharsets.UTF_8)));
        return signedJWT.serialize();
    }
}
