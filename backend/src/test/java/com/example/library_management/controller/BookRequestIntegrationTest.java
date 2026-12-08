package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BookRequest;
import com.example.library_management.domain.BookRequestStatus;
import com.example.library_management.domain.BorrowRecord;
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
class BookRequestIntegrationTest {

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
    void studentRequestAndLibrarianApprovalDoNotAllocateStockOrCreateLoan() throws Exception {
        Book book = bookRepository.save(new Book("Clean Architecture", "Robert C. Martin", "9780134494166", csCategory, 2));

        // Even if payload contains an extra studentId, authenticated studentA is used
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookId": %d,
                                  "studentId": "%s",
                                  "notes": "Need for SE course"
                                }
                                """.formatted(book.getId(), studentB.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value(studentA.getId().toString()))
                .andExpect(jsonPath("$.bookId").value(book.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.notes").value("Need for SE course"));

        BookRequest created = bookRequestRepository.findAll().getFirst();

        // Student A can list own requests
        mockMvc.perform(get("/api/v1/requests/my?status=PENDING")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(created.getId()));

        // Librarian lists all requests and approves
        mockMvc.perform(get("/api/v1/requests?status=PENDING")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(post("/api/v1/requests/" + created.getId() + "/approve")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.reviewedById").value(librarian.getId().toString()));

        // Stock and loans remain untouched (Step 11 handles physical issue)
        Book reloaded = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(2, reloaded.getAvailableCopies());
        assertEquals(0, reloaded.getBorrowedCopies());
        assertEquals(0, borrowRecordRepository.count());

        assertTrue(notificationRepository.findAll().stream()
                .anyMatch(n -> n.getRecipient().getId().equals(studentA.getId())
                        && "BOOK_REQUEST_APPROVED".equals(n.getType())));
        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(a -> "BOOK_REQUEST_APPROVED".equals(a.getAction())));
    }

    @Test
    void rejectionCancellationAndInvalidTransitionsWorkAsExpected() throws Exception {
        Book book1 = bookRepository.save(new Book("Design Patterns", "GoF", "9780201633610", csCategory, 1));
        Book book2 = bookRepository.save(new Book("Refactoring", "Martin Fowler", "9780134757599", csCategory, 1));

        BookRequest req1 = bookRequestRepository.save(new BookRequest(studentA, book1, null));
        BookRequest req2 = bookRequestRepository.save(new BookRequest(studentA, book2, null));

        // Blank rejection reason fails validation
        mockMvc.perform(post("/api/v1/requests/" + req1.getId() + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.reason").exists());

        // Admin rejects req1
        mockMvc.perform(post("/api/v1/requests/" + req1.getId() + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Copy reserved for faculty\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Copy reserved for faculty"));

        // Cannot approve an already rejected request
        mockMvc.perform(post("/api/v1/requests/" + req1.getId() + "/approve")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isConflict());

        // Student A cancels req2
        mockMvc.perform(delete("/api/v1/requests/" + req2.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // Cannot cancel twice
        mockMvc.perform(delete("/api/v1/requests/" + req2.getId())
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isConflict());
    }

    @Test
    void enforcesDuplicatePendingAvailabilityArchivedAndLoanLimitRules() throws Exception {
        Book availableBook = bookRepository.save(new Book("Algorithms", "CLRS", "9780262046305", csCategory, 2));
        Book zeroStockBook = bookRepository.save(new Book("Zero Copies", "Author", "9780000000010", csCategory, 0));
        Book archivedBook = new Book("Archived Book", "Author", "9780000000011", csCategory, 2);
        archivedBook.archive();
        archivedBook = bookRepository.save(archivedBook);

        // Unavailable book rejected
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + zeroStockBook.getId() + "}"))
                .andExpect(status().isConflict());

        // Archived book rejected
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + archivedBook.getId() + "}"))
                .andExpect(status().isConflict());

        // First request succeeds
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + availableBook.getId() + "}"))
                .andExpect(status().isCreated());

        // Duplicate pending request rejected
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + availableBook.getId() + "}"))
                .andExpect(status().isConflict());

        // Student B reaches maxActiveLoansPerStudent (2)
        Book loanBook1 = bookRepository.save(new Book("Loan 1", "A", null, csCategory, 1));
        Book loanBook2 = bookRepository.save(new Book("Loan 2", "B", null, csCategory, 1));
        loanBook1.allocateCopy();
        loanBook2.allocateCopy();
        bookRepository.save(loanBook1);
        bookRepository.save(loanBook2);

        Instant now = Instant.now();
        borrowRecordRepository.save(BorrowRecord.issue(null, loanBook1, studentB, librarian, now, now.plus(14, ChronoUnit.DAYS)));
        borrowRecordRepository.save(BorrowRecord.issue(null, loanBook2, studentB, librarian, now, now.plus(14, ChronoUnit.DAYS)));

        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + availableBook.getId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void enforcesRoleAndOwnershipPermissions() throws Exception {
        Book book = bookRepository.save(new Book("Operating Systems", "Silberschatz", "9781119800361", csCategory, 2));
        BookRequest reqA = bookRequestRepository.save(new BookRequest(studentA, book, null));

        // Staff cannot create student borrow request
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + book.getId() + "}"))
                .andExpect(status().isForbidden());

        // Student cannot list all requests or approve/reject
        mockMvc.perform(get("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/requests/" + reqA.getId() + "/approve")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/requests/" + reqA.getId() + "/reject")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Nope\"}"))
                .andExpect(status().isForbidden());

        // Student B cannot view or cancel Student A's request
        mockMvc.perform(get("/api/v1/requests/" + reqA.getId())
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/requests/" + reqA.getId())
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void concurrentDuplicateRequestsAndConcurrentApprovalsAllowOnlyOneWinner() throws Exception {
        Book book = bookRepository.save(new Book("Concurrency in Practice", "Brian Goetz", "9780321349606", csCategory, 3));

        // 1. Concurrent duplicate request creation by same student
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> createStatuses = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            createStatuses.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/v1/requests")
                                .header("Authorization", "Bearer " + studentAToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"bookId\":" + book.getId() + "}"))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }));
        }

        ready.await();
        start.countDown();

        List<Integer> createResults = new ArrayList<>();
        for (Future<Integer> future : createStatuses) {
            createResults.add(future.get());
        }
        assertEquals(1, createResults.stream().filter(s -> s == 201).count());
        assertEquals(1, createResults.stream().filter(s -> s == 409).count());
        assertEquals(1, bookRequestRepository.findAll().size());

        // 2. Concurrent approval on the same PENDING request
        Long requestId = bookRequestRepository.findAll().getFirst().getId();
        CountDownLatch approveReady = new CountDownLatch(threads);
        CountDownLatch approveStart = new CountDownLatch(1);
        List<Future<Integer>> approveStatuses = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            String token = (i == 0) ? librarianToken : adminToken;
            approveStatuses.add(pool.submit(() -> {
                approveReady.countDown();
                approveStart.await();
                return mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                                .header("Authorization", "Bearer " + token))
                        .andReturn()
                        .getResponse()
                        .getStatus();
            }));
        }

        approveReady.await();
        approveStart.countDown();

        List<Integer> approveResults = new ArrayList<>();
        for (Future<Integer> future : approveStatuses) {
            approveResults.add(future.get());
        }
        pool.shutdown();

        assertEquals(1, approveResults.stream().filter(s -> s == 200).count());
        assertEquals(1, approveResults.stream().filter(s -> s == 409).count());
        assertEquals(BookRequestStatus.APPROVED, bookRequestRepository.findById(requestId).orElseThrow().getStatus());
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
