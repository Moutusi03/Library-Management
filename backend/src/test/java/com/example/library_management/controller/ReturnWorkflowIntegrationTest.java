package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Book;
import com.example.library_management.domain.BorrowRecord;
import com.example.library_management.domain.BorrowStatus;
import com.example.library_management.domain.Category;
import com.example.library_management.domain.Profile;
import com.example.library_management.domain.ReturnRequestStatus;
import com.example.library_management.domain.Role;
import com.example.library_management.repository.AuditLogRepository;
import com.example.library_management.repository.BookRepository;
import com.example.library_management.repository.BookRequestRepository;
import com.example.library_management.repository.BorrowRecordRepository;
import com.example.library_management.repository.CategoryRepository;
import com.example.library_management.repository.NotificationRepository;
import com.example.library_management.repository.ProfileRepository;
import com.example.library_management.repository.ReturnRequestRepository;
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
import org.junit.jupiter.api.AfterEach;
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
class ReturnWorkflowIntegrationTest {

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
    private ReturnRequestRepository returnRequestRepository;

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

        cleanDatabase();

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

    @AfterEach
    void tearDown() {
        cleanDatabase();
    }

    private void cleanDatabase() {
        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        returnRequestRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void studentReturnRequestDoesNotRestoreStockUntilLibrarianConfirmsReceipt() throws Exception {
        Book book = new Book("Domain-Driven Design", "Eric Evans", "9780321125217", csCategory, 2);
        book.allocateCopy();
        book = bookRepository.save(book); // 1 available, 1 borrowed

        Instant now = Instant.now();
        BorrowRecord loan = borrowRecordRepository.save(
                BorrowRecord.issue(null, book, studentA, librarian, now.minus(5, ChronoUnit.DAYS), now.plus(9, ChronoUnit.DAYS))
        );

        // Student B cannot request return for Student A's loan
        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/return-request")
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Student A requests return
        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/return-request")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNote\":\"Returning at front desk\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.borrowRecordId").value(loan.getId()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.borrowStatus").value("RETURN_REQUESTED"));

        // Stock must NOT be restored yet
        Book afterRequest = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(1, afterRequest.getAvailableCopies());
        assertEquals(1, afterRequest.getBorrowedCopies());

        // Duplicate return request fails with 409
        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/return-request")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isConflict());

        // Student cannot confirm physical return
        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/confirm-return")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        // Librarian lists pending return requests and confirms receipt
        mockMvc.perform(get("/api/v1/return-requests?status=PENDING")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/confirm-return")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.returnedConfirmedById").value(librarian.getId().toString()))
                .andExpect(jsonPath("$.overdue").value(false));

        // Stock is now restored exactly once
        Book afterConfirm = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(2, afterConfirm.getTotalCopies());
        assertEquals(2, afterConfirm.getAvailableCopies());
        assertEquals(0, afterConfirm.getBorrowedCopies());

        var rr = returnRequestRepository.findAll().getFirst();
        assertEquals(ReturnRequestStatus.CONFIRMED, rr.getStatus());
        assertNotNull(rr.getConfirmedAt());

        // Double confirmation is rejected with 409 and does not over-restore stock
        mockMvc.perform(post("/api/v1/loans/" + loan.getId() + "/confirm-return")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        assertEquals(2, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(a -> "LOAN_RETURN_CONFIRMED".equals(a.getAction())));
        assertTrue(notificationRepository.findAll().stream()
                .anyMatch(n -> "LOAN_RETURN_CONFIRMED".equals(n.getType())));
    }

    @Test
    void rejectReturnRevertsLoanToIssuedAndTracksOverdueDynamically() throws Exception {
        Book book = new Book("Computer Networks", "Tanenbaum", "9780132126953", csCategory, 1);
        book.allocateCopy();
        book = bookRepository.save(book);

        Instant now = Instant.now();
        // Overdue loan (due 3 days ago)
        BorrowRecord overdueLoan = borrowRecordRepository.save(
                BorrowRecord.issue(null, book, studentA, librarian, now.minus(17, ChronoUnit.DAYS), now.minus(3, ChronoUnit.DAYS))
        );

        // Overdue flag is true dynamically in UTC
        mockMvc.perform(get("/api/v1/loans/my")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].overdue").value(true));

        // Student requests return
        mockMvc.perform(post("/api/v1/loans/" + overdueLoan.getId() + "/return-request")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overdue").value(true));

        // Admin rejects return request because book wasn't handed in
        mockMvc.perform(post("/api/v1/loans/" + overdueLoan.getId() + "/reject-return")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Book not received at desk\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.borrowStatus").value("ISSUED"));

        assertEquals(BorrowStatus.ISSUED, borrowRecordRepository.findById(overdueLoan.getId()).orElseThrow().getStatus());
        assertEquals(0, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());

        // Student can request return again later and staff can confirm
        mockMvc.perform(post("/api/v1/loans/" + overdueLoan.getId() + "/return-request")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/loans/" + overdueLoan.getId() + "/confirm-return")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.overdue").value(false));

        assertEquals(1, bookRepository.findById(book.getId()).orElseThrow().getAvailableCopies());
    }

    @Test
    void concurrentReturnConfirmationsRestoreStockExactlyOnce() throws Exception {
        Book book = new Book("Concurrent Returns", "Author", "9780000000123", csCategory, 1);
        book.allocateCopy();
        book = bookRepository.save(book);

        Instant now = Instant.now();
        BorrowRecord loan = borrowRecordRepository.save(
                BorrowRecord.issue(null, book, studentA, librarian, now.minus(2, ChronoUnit.DAYS), now.plus(12, ChronoUnit.DAYS))
        );

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> futures = new ArrayList<>();

        Long loanId = loan.getId();
        for (int i = 0; i < 2; i++) {
            String token = (i == 0) ? librarianToken : adminToken;
            futures.add(pool.submit(() -> {
                ready.countDown();
                start.await();
                return mockMvc.perform(post("/api/v1/loans/" + loanId + "/confirm-return")
                                .header("Authorization", "Bearer " + token))
                        .andReturn().getResponse().getStatus();
            }));
        }

        ready.await();
        start.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : futures) {
            statuses.add(f.get());
        }
        pool.shutdown();

        assertEquals(1, statuses.stream().filter(s -> s == 200).count());
        assertEquals(1, statuses.stream().filter(s -> s == 409).count());

        Book reloaded = bookRepository.findById(book.getId()).orElseThrow();
        assertEquals(1, reloaded.getTotalCopies());
        assertEquals(1, reloaded.getAvailableCopies());
        assertEquals(0, reloaded.getBorrowedCopies());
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
