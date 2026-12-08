package com.example.library_management.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.domain.SystemSetting;
import com.example.library_management.repository.AuditLogRepository;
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
import java.util.Date;
import java.util.Map;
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
class ProfileAndUserAdminIntegrationTest {

    private static final String TEST_SECRET = "test-only-hs256-secret-key-at-least-32-bytes-long";
    private static final String TEST_ISSUER = "https://test-project.supabase.co/auth/v1";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private SystemSettingRepository systemSettingRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private MockMvc mockMvc;

    private UUID adminId;
    private UUID librarianId;
    private UUID studentId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        auditLogRepository.deleteAll();
        profileRepository.deleteAll();
        systemSettingRepository.deleteAll();
        systemSettingRepository.save(new SystemSetting(14, 3, true));

        adminId = UUID.randomUUID();
        librarianId = UUID.randomUUID();
        studentId = UUID.randomUUID();

        profileRepository.save(new Profile(adminId, "admin@university.edu", "Admin User", Role.ADMIN));
        profileRepository.save(new Profile(librarianId, "librarian@university.edu", "Librarian User", Role.LIBRARIAN));

        Profile student = new Profile(studentId, "student@university.edu", "Ayesha Rahman", Role.STUDENT);
        student.setStudentId("STU-2026-001");
        profileRepository.save(student);
    }

    @Test
    void firstLoginProvisionCreatesStudentAndIgnoresMetadataRole() throws Exception {
        UUID newUserId = UUID.randomUUID();
        String token = signJwt(
                newUserId,
                "newstudent@university.edu",
                Map.of("full_name", "Tariq Hasan", "student_id", "STU-2026-099", "role", "ADMIN")
        );

        mockMvc.perform(post("/api/v1/me/provision")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"department\":\"Computer Science\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(newUserId.toString()))
                .andExpect(jsonPath("$.email").value("newstudent@university.edu"))
                .andExpect(jsonPath("$.fullName").value("Tariq Hasan"))
                .andExpect(jsonPath("$.studentId").value("STU-2026-099"))
                .andExpect(jsonPath("$.department").value("Computer Science"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // Idempotent repeat call returns same profile
        mockMvc.perform(post("/api/v1/me/provision")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        assertEquals(1, auditLogRepository.count());
    }

    @Test
    void studentCanReadAndUpdateOwnProfileWithValidation() throws Exception {
        String studentToken = signJwt(studentId, "student@university.edu", Map.of());

        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("student@university.edu"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        mockMvc.perform(patch("/api/v1/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Ayesha R.\",\"studentId\":\"STU-2026-001\",\"department\":\"CSE\",\"phone\":\"+8801700000000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Ayesha R."))
                .andExpect(jsonPath("$.department").value("CSE"));

        mockMvc.perform(patch("/api/v1/me")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }

    @Test
    void staffCanInspectStudentsAndStudentIsDenied() throws Exception {
        String studentToken = signJwt(studentId, "student@university.edu", Map.of());
        String librarianToken = signJwt(librarianId, "librarian@university.edu", Map.of());

        mockMvc.perform(get("/api/v1/staff/students")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/staff/students")
                        .queryParam("search", "Ayesha")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].email").value("student@university.edu"));

        mockMvc.perform(get("/api/v1/staff/students/{id}", studentId)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(studentId.toString()));

        // Librarian cannot inspect an ADMIN profile via staff student endpoint
        mockMvc.perform(get("/api/v1/staff/students/{id}", adminId)
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanManageRolesAndStatusWhileNonAdminsAreDenied() throws Exception {
        String studentToken = signJwt(studentId, "student@university.edu", Map.of());
        String librarianToken = signJwt(librarianId, "librarian@university.edu", Map.of());
        String adminToken = signJwt(adminId, "admin@university.edu", Map.of());

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", studentId)
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", studentId)
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LIBRARIAN\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", studentId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"LIBRARIAN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("LIBRARIAN"));

        mockMvc.perform(patch("/api/v1/admin/users/{id}/status", librarianId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // Admin cannot demote or deactivate self
        mockMvc.perform(patch("/api/v1/admin/users/{id}/role", adminId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"STUDENT\"}"))
                .andExpect(status().isForbidden());

        assertEquals(2, auditLogRepository.count());
    }

    @Test
    void unprovisionedAuthUserGets403OnGetMeThenProvisionsStudentFromJwtMetadata() throws Exception {
        UUID existingAuthUserId = UUID.randomUUID();
        String token = signJwt(
                existingAuthUserId,
                "existing.student@university.edu",
                Map.of("full_name", "Existing Auth User", "student_id", "252-15-999")
        );

        // 1. Before provisioning, GET /api/v1/me returns 403 (ROLE_UNPROVISIONED)
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        // 2. Calling POST /api/v1/me/provision without a body provisions STUDENT using JWT metadata
        mockMvc.perform(post("/api/v1/me/provision")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(existingAuthUserId.toString()))
                .andExpect(jsonPath("$.email").value("existing.student@university.edu"))
                .andExpect(jsonPath("$.fullName").value("Existing Auth User"))
                .andExpect(jsonPath("$.studentId").value("252-15-999"))
                .andExpect(jsonPath("$.role").value("STUDENT"));

        // 3. Subsequent GET /api/v1/me succeeds with STUDENT role
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    private static String signJwt(UUID subject, String email, Map<String, Object> userMetadata)
            throws JOSEException {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .subject(subject.toString())
                .claim("email", email)
                .issuer(TEST_ISSUER)
                .audience("authenticated")
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(Instant.now().plusSeconds(300)));

        if (!userMetadata.isEmpty()) {
            claims.claim("user_metadata", userMetadata);
        }

        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims.build());
        signedJWT.sign(new MACSigner(TEST_SECRET.getBytes(StandardCharsets.UTF_8)));
        return signedJWT.serialize();
    }
}
