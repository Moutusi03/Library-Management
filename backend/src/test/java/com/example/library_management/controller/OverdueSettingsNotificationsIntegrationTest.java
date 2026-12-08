package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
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
import com.example.library_management.domain.Notification;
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
import com.example.library_management.repository.ReturnRequestRepository;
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
import java.util.Date;
import java.util.UUID;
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
        "app.supabase.jwt-audience=authenticated",
        "app.overdue.scheduler-enabled=false"
})
class OverdueSettingsNotificationsIntegrationTest {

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

    @Autowired
    private SystemSettingRepository systemSettingRepository;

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
        systemSettingRepository.save(new SystemSetting(14, 3, true));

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
        systemSettingRepository.save(new SystemSetting(14, 3, true));
    }

    private void cleanDatabase() {
        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        returnRequestRepository.deleteAll();
        borrowRecordRepository.deleteAll();
        bookRequestRepository.deleteAll();
        bookRepository.deleteAll();
        categoryRepository.deleteAll();
        systemSettingRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void overdueEndpointsFilterActiveOverdueLoansAndComputeDaysInUtc() throws Exception {
        Book book1 = new Book("Overdue Book", "Author 1", "9780000000201", csCategory, 2);
        Book book2 = new Book("Current Book", "Author 2", "9780000000202", csCategory, 2);
        book1.allocateCopy();
        book1.allocateCopy();
        book2.allocateCopy();
        book1 = bookRepository.save(book1);
        book2 = bookRepository.save(book2);

        Instant now = Instant.now();
        // Student A: 1 overdue active loan (5 days overdue)
        borrowRecordRepository.save(BorrowRecord.issue(
                null, book1, studentA, librarian, now.minus(19, ChronoUnit.DAYS), now.minus(5, ChronoUnit.DAYS)));
        // Student B: 1 returned loan whose dueAt was in the past (must NOT appear as overdue)
        BorrowRecord returnedPast = BorrowRecord.issue(
                null, book1, studentB, librarian, now.minus(20, ChronoUnit.DAYS), now.minus(6, ChronoUnit.DAYS));
        returnedPast.confirmReturn(librarian, now.minus(1, ChronoUnit.DAYS));
        borrowRecordRepository.save(returnedPast);
        // Student A: 1 active loan not yet due
        borrowRecordRepository.save(BorrowRecord.issue(
                null, book2, studentA, librarian, now.minus(2, ChronoUnit.DAYS), now.plus(12, ChronoUnit.DAYS)));

        // Student cannot access staff overdue list
        mockMvc.perform(get("/api/v1/loans/overdue")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        // Librarian sees only the 1 active overdue loan
        mockMvc.perform(get("/api/v1/loans/overdue")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].bookTitle").value("Overdue Book"))
                .andExpect(jsonPath("$.content[0].overdue").value(true))
                .andExpect(jsonPath("$.content[0].overdueDays").value(5));

        // Student A sees own overdue loan; Student B sees 0
        mockMvc.perform(get("/api/v1/loans/my/overdue")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get("/api/v1/loans/my/overdue")
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void systemSettingsAreAdminUpdatableAndEnforcedByBorrowingPolicies() throws Exception {
        // Student cannot read or update settings
        mockMvc.perform(get("/api/v1/settings")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        // Librarian can read, cannot update
        mockMvc.perform(get("/api/v1/settings")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultLoanDays").value(14))
                .andExpect(jsonPath("$.maxActiveLoansPerStudent").value(3));

        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":7,\"maxActiveLoansPerStudent\":1,\"allowSelfRegistration\":false}"))
                .andExpect(status().isForbidden());

        // Validation rejects invalid bounds
        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":0,\"maxActiveLoansPerStudent\":51,\"allowSelfRegistration\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.defaultLoanDays").exists())
                .andExpect(jsonPath("$.fieldErrors.maxActiveLoansPerStudent").exists());

        // Admin updates settings to 7 days and max 1 active loan
        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":7,\"maxActiveLoansPerStudent\":1,\"allowSelfRegistration\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultLoanDays").value(7))
                .andExpect(jsonPath("$.maxActiveLoansPerStudent").value(1))
                .andExpect(jsonPath("$.allowSelfRegistration").value(false));

        assertTrue(auditLogRepository.findAll().stream()
                .anyMatch(a -> "SYSTEM_SETTINGS_UPDATED".equals(a.getAction())));

        // Issue a book -> dueAt uses new 7-day policy
        Book book1 = bookRepository.save(new Book("Book 1", "Author", "9780000000301", csCategory, 2));
        Book book2 = bookRepository.save(new Book("Book 2", "Author", "9780000000302", csCategory, 2));
        BookRequest req1 = new BookRequest(studentA, book1, null);
        req1.approve(librarian, Instant.now());
        req1 = bookRequestRepository.save(req1);

        mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + req1.getId() + "}"))
                .andExpect(status().isCreated());

        BorrowRecord issued = borrowRecordRepository.findAll().getFirst();
        assertEquals(7, Duration.between(issued.getIssuedAt(), issued.getDueAt()).toDays());

        // Student A now has 1 active loan -> new request blocked by updated maxActiveLoansPerStudent = 1
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + book2.getId() + "}"))
                .andExpect(status().isConflict());
    }

    @Test
    void notificationsEnforceStrictOwnershipAndIdempotentOverdueDispatch() throws Exception {
        Book book = new Book("Overdue Notification Book", "Author", "9780000000401", csCategory, 1);
        book.allocateCopy();
        book = bookRepository.save(book);

        Instant now = Instant.now();
        borrowRecordRepository.save(BorrowRecord.issue(
                null, book, studentA, librarian, now.minus(16, ChronoUnit.DAYS), now.minus(2, ChronoUnit.DAYS)));

        // Student cannot trigger overdue dispatch
        mockMvc.perform(post("/api/v1/notifications/overdue/dispatch")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isForbidden());

        // Librarian dispatches overdue notifications -> 1 created
        mockMvc.perform(post("/api/v1/notifications/overdue/dispatch")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        // Repeated dispatch does NOT create duplicates -> 0 created
        mockMvc.perform(post("/api/v1/notifications/overdue/dispatch")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));

        assertEquals(1, notificationRepository.count());
        Notification notif = notificationRepository.findAll().getFirst();

        // Admin, Librarian, and Student B cannot mark Student A's notification as read
        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + studentBToken))
                .andExpect(status().isForbidden());

        // Student A checks unread count, lists unread, and marks as read
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        mockMvc.perform(get("/api/v1/notifications?unreadOnly=true")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].type").value("LOAN_OVERDUE"));

        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true));

        // Add another unread notification for Student A and test read-all
        notificationRepository.save(new Notification(studentA, "INFO", "Reminder", "Test", null, null));
        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(1));

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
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
