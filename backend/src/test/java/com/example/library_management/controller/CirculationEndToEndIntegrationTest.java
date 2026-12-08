package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.BorrowRecord;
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
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.supabase.jwt-secret=test-only-hs256-secret-key-at-least-32-bytes-long",
        "app.supabase.jwt-issuer=https://test-project.supabase.co/auth/v1",
        "app.supabase.jwt-audience=authenticated",
        "app.cors.allowed-origins=http://localhost:3000",
        "app.overdue.scheduler-enabled=false"
})
class CirculationEndToEndIntegrationTest {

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

    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");
    private MockMvc mockMvc;

    private Profile admin;
    private Profile librarian;
    private String adminToken;
    private String librarianToken;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        cleanDatabase();
        systemSettingRepository.save(new SystemSetting(14, 3, true));

        admin = profileRepository.save(new Profile(UUID.randomUUID(), "admin@university.edu", "Admin User", Role.ADMIN));
        librarian = profileRepository.save(new Profile(UUID.randomUUID(), "librarian@university.edu", "Librarian User", Role.LIBRARIAN));

        adminToken = signJwt(admin.getId(), admin.getEmail(), Map.of());
        librarianToken = signJwt(librarian.getId(), librarian.getEmail(), Map.of());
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
    void fullCirculationAndCorsEndToEndWorkflow() throws Exception {
        // 1. CORS preflight for Next.js origin
        mockMvc.perform(options("/api/v1/books")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

        // 2. New student provisions profile on first login
        UUID studentId = UUID.randomUUID();
        String studentToken = signJwt(
                studentId,
                "e2estudent@university.edu",
                Map.of("full_name", "E2E Student", "student_id", "STU-2026-777")
        );

        mockMvc.perform(post("/api/v1/me/provision")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Software Engineering\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // 3. Admin updates loan policy to 10 days, max 2 active loans
        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":10,\"maxActiveLoansPerStudent\":2,\"allowSelfRegistration\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultLoanDays").value(10));

        // 4. Librarian creates category & book (2 copies)
        MvcResult catResult = mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Software Engineering\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long categoryId = readId(catResult);

        MvcResult bookResult = mockMvc.perform(post("/api/v1/books")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Pragmatic Programmer",
                                  "author": "Andy Hunt",
                                  "isbn": "978-0-13-595705-9",
                                  "categoryId": %d,
                                  "totalCopies": 2
                                }
                                """.formatted(categoryId)))
                .andExpect(status().isCreated())
                .andReturn();
        long bookId = readId(bookResult);

        // 5. Student searches catalog and submits borrow request
        mockMvc.perform(get("/api/v1/books?search=Pragmatic")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].availableCopies").value(2));

        MvcResult reqResult = mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":" + bookId + ",\"notes\":\"E2E borrow\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        long requestId = readId(reqResult);

        // 6. Librarian approves request (stock remains 2)
        mockMvc.perform(post("/api/v1/requests/" + requestId + "/approve")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        assertEquals(2, bookRepository.findById(bookId).orElseThrow().getAvailableCopies());

        // 7. Librarian issues physical copy (stock becomes 1, dueAt = +10 days)
        MvcResult loanResult = mockMvc.perform(post("/api/v1/loans/issue")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"requestId\":" + requestId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ISSUED"))
                .andReturn();
        long loanId = readId(loanResult);

        BorrowRecord issued = borrowRecordRepository.findById(loanId).orElseThrow();
        assertEquals(10, Duration.between(issued.getIssuedAt(), issued.getDueAt()).toDays());
        assertEquals(1, bookRepository.findById(bookId).orElseThrow().getAvailableCopies());

        // 8. Student requests return (stock remains 1)
        mockMvc.perform(post("/api/v1/loans/" + loanId + "/return-request")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNote\":\"Returning today\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.borrowStatus").value("RETURN_REQUESTED"));
        assertEquals(1, bookRepository.findById(bookId).orElseThrow().getAvailableCopies());

        // 9. Librarian confirms physical return (stock restored to 2)
        mockMvc.perform(post("/api/v1/loans/" + loanId + "/confirm-return")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"));

        var finalBook = bookRepository.findById(bookId).orElseThrow();
        assertEquals(2, finalBook.getAvailableCopies());
        assertEquals(0, finalBook.getBorrowedCopies());

        // 10. Student checks notifications and marks all read
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(5));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(5));

        assertTrue(auditLogRepository.count() >= 6);
    }

    private long readId(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        Matcher matcher = ID_PATTERN.matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("No numeric id found in response: " + body);
        }
        return Long.parseLong(matcher.group(1));
    }

    private String signJwt(UUID userId, String email, Map<String, Object> metadata) throws JOSEException {
        Instant now = Instant.now();
        JWTClaimsSet.Builder builder = new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issuer(TEST_ISSUER)
                .audience("authenticated")
                .claim("email", email)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(3600)));
        if (!metadata.isEmpty()) {
            builder.claim("user_metadata", metadata);
        }
        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), builder.build());
        signedJWT.sign(new MACSigner(TEST_SECRET.getBytes(StandardCharsets.UTF_8)));
        return signedJWT.serialize();
    }
}
