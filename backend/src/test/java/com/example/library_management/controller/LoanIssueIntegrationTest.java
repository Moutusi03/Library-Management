package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.Category;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.repository.AuditLogRepository;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.CategoryRepository;
import com.example.library_management.repository.NotificationRepository;
import com.example.library_management.repository.ProfileRepository;
import com.example.library_management.repository.SystemSettingRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class LoanIssueIntegrationTest {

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
    private BookRequestRepository bookRequestRepository;

    @Autowired
    private BorrowRecordRepository borrowRecordRepository;

    @Autowired
    private SystemSettingRepository systemSettingRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private MockMvc mockMvc;

    private Profile admin;
    private Profile librarian;
    private Profile studentA;
    private Profile studentB;
    private String adminToken;
    private String librarianToken;
    private String studentAToken;
    private String studentBToken;
    private Category csCategory;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        profileRepository.deleteAll();
        systemSettingRepository.deleteAll();

        systemSettingRepository.save(new SystemSetting(14, 2, true));

        admin = profileRepository.save(new Profile(UUID.randomUUID(), "admin@university.edu", "Admin User", Role.ADMIN));
        librarian = profileRepository.save(new Profile(UUID.randomUUID(), "librarian@university.edu", "Librarian User", Role.LIBRARIAN));
        studentA = profileRepository.save(new Profile(UUID.randomUUID(), "studenta@university.edu", "Student A", Role.STUDENT));
        studentB = profileRepository.save(new Profile(UUID.randomUUID(), "studentb@university.edu", "Student B", Role.STUDENT));

        adminToken = signJwt(admin.getId(), admin.getEmail());
        librarianToken = signJwt(librarian.getId(), librarian.getEmail());
        studentAToken = signJwt(studentA.getId(), studentA.getEmail());
        studentBToken = signJwt(studentB.getId(), studentB.getEmail());

        csCategory = categoryRepository.save(new Category("Computer Science", "computer-science", null));
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void librarianIssuesApprovedRequestAtomicallyWithConfiguredDueDateAndAudit() throws Exception {
        Book book = bookRepository.save(new Book("Clean Code", "Robert C. Martin", "9780132350884", csCategory, 3));
        BookRequest req = new BookRequest(studentA, book, null);
        req.approve(librarian, Instant.now());
        req = bookRequestRepository.save(req);

        // Student cannot issue
        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + req.getId() + "}"))
                .andExpect(status().isForbidden());

        // Librarian issues approved request
        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + req.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value(req.getId()))
                .andExpect(jsonPath("$.studentId").value(studentA.getId().toString()))
                .andExpect(jsonPath("$.issuedById").value(librarian.getId().toString()))
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andExpect(jsonPath("$.overdue").value(false));

        Book updatedBook = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(3, updatedBook.getTotalCopies());
        assertEquals(2, updatedBook.getAvailableCopies());
        assertEquals(1, updatedBook.getBorrowedCopies());

        BorrowRecord loan = borrowRecordRepository.findAll().getFirst();
        assertEquals(14, Duration.between(loan.getIssuedAt(), loan.getDueAt()).toDays());
        assertEquals(BorrowStatus.ISSUED, loan.getStatus());

        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(a -> "LOAN_ISSUED".equals(a.getAction())));
        assertTrue(notificationRepository.findAll().stream()
                .anyMatch(n -> n.getRecipient().getId().equals(studentA.getId())
                        && "LOAN_ISSUED".equals(n.getType())));

        // Student A can view own loans; Student B gets 403 on Student A's loan
        mockMvc.perform(get("/api/v1/loans/my")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/loans/" + loan.getId())
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Duplicate issue on same request fails with 409 and does not double-allocate
        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + req.getId() + "}"))
                .andExpect(status().isConflict());

        assertEquals(1, borrowRecordRepository.count());
        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void referenceBookUsesShortTermThreeDayDueDate() throws Exception {
        Category refCat = categoryRepository.save(new Category("Reference & General", "reference-general", null));
        Book refBook = bookRepository.save(new Book("Oxford Dictionary", "Oxford", "9780199571123", refCat, 2));
        BookRequest req = new BookRequest(studentA, refBook, null);
        req.approve(librarian, Instant.now());
        req = bookRequestRepository.save(req);

        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + req.getId() + "}"))
                .andExpect(status().isCreated());

        BorrowRecord loan = borrowRecordRepository.findAll().getFirst();
        assertEquals(3, Duration.between(loan.getIssuedAt(), loan.getDueAt()).toDays());
    }

    @Test
    void rejectsNonApprovedRequestsUnavailableStockLoanLimitAndInactiveStudent() throws Exception {
        Book book = bookRepository.save(new Book("Compilers", "Aho", "9780321486813", csCategory, 1));
        BookRequest pendingReq = bookRequestRepository.save(new BookRequest(studentA, book, null));

        // PENDING request cannot be issued
        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + pendingReq.getId() + "}"))
                .andExpect(status().isConflict());

        // Approve request, then exhaust stock before issue
        pendingReq.approve(librarian, Instant.now());
        bookRequestRepository.save(pendingReq);
        book.allocateCopy();
        bookRepository.save(book);

        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + pendingReq.getId() + "}"))
                .andExpect(status().isConflict());
        assertEquals(0, borrowRecordRepository.count());

        // Restore stock, but hit student loan limit (2)
        book.restoreCopy();
        bookRepository.save(book);
        Book b1 = bookRepository.save(new Book("B1", "A", null, csCategory, 1));
        Book b2 = bookRepository.save(new Book("B2", "B", null, csCategory, 1));
        b1.allocateCopy();
        b2.allocateCopy();
        bookRepository.save(b1);
        bookRepository.save(b2);
        Instant now = Instant.now();
        borrowRecordRepository.save(BorrowRecord.issue(null, b1, studentA, librarian, now, now.plus(14, ChronoUnit.DAYS)));
        borrowRecordRepository.save(BorrowRecord.issue(null, b2, studentA, librarian, now, now.plus(14, ChronoUnit.DAYS)));

        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + pendingReq.getId() + "}"))
                .andExpect(status().isConflict());

        // Inactive student cannot be issued a book
        BookRequest reqB = new BookRequest(studentB, book, null);
        reqB.approve(librarian, Instant.now());
        reqB = bookRequestRepository.save(reqB);
        studentB.setActive(false);
        profileRepository.save(studentB);

        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + reqB.getId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void concurrentIssueOnLastCopyAndSameRequestPreventsNegativeStockAndDuplicates() throws Exception {
        Book singleCopyBook = bookRepository.save(new Book("Last Copy Book", "Author", "9780000000099", csCategory, 1));

        BookRequest reqA = new BookRequest(studentA, singleCopyBook, null);
        reqA.approve(librarian, Instant.now());
        reqA = bookRequestRepository.save(reqA);

        BookRequest reqB = new BookRequest(studentB, singleCopyBook, null);
        reqB.approve(librarian, Instant.now());
        reqB = bookRequestRepository.save(reqB);

        // 1. Two approved requests competing for the last 1 copy
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();

        Long reqAId = reqA.getId();
        Long reqBId = reqB.getId();

        results.add(pool.submit(() -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/v1/loans/issue")
                            .header("Authorization", "Bearer " + librarianToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"requestId\":" + reqAId + "}"))
                    .andReturn().getResponse().getStatus();
        }));
        results.add(pool.submit(() -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/v1/loans/issue")
                            .header("Authorization", "Bearer " + adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"requestId\":" + reqBId + "}"))
                    .andReturn().getResponse().getStatus();
        }));

        ready.await();
        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get());
        }
        pool.shutdown();

        assertEquals(1, statuses.stream().filter(s -> s == 201).count());
        assertEquals(1, statuses.stream().filter(s -> s == 409).count());

        Book reloaded = bookRepository.findById(singleCopyBook.getId()).orElseThrow();
        assertEquals(1, reloaded.getTotalCopies());
        assertEquals(0, reloaded.getAvailableCopies());
        assertEquals(1, reloaded.getBorrowedCopies());
        assertEquals(1, borrowRecordRepository.count());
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
