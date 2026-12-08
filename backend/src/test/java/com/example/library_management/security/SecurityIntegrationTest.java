package com.example.library_management.security;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.repository.ProfileRepository;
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
        "app.cors.allowed-origins=http://localhost:3000"
})
class SecurityIntegrationTest {

    private static final String TEST_SECRET = "test-only-hs256-secret-key-at-least-32-bytes-long";
    private static final String TEST_ISSUER = "https://test-project.supabase.co/auth/v1";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileRepository profileRepository;

    private MockMvc mockMvc;

    private UUID adminId;
    private UUID librarianId;
    private UUID studentId;
    private UUID inactiveId;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();

        profileRepository.deleteAll();

        adminId = UUID.randomUUID();
        librarianId = UUID.randomUUID();
        studentId = UUID.randomUUID();
        inactiveId = UUID.randomUUID();

        profileRepository.save(new Profile(adminId, "admin@university.edu", "Admin User", Role.ADMIN));
        profileRepository.save(new Profile(librarianId, "librarian@university.edu", "Librarian User", Role.LIBRARIAN));
        profileRepository.save(new Profile(studentId, "student@university.edu", "Student User", Role.STUDENT));

        Profile inactive = new Profile(inactiveId, "inactive@university.edu", "Inactive User", Role.STUDENT);
        inactive.setActive(false);
        profileRepository.save(inactive);
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void missingTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/v1/test/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }

    @Test
    void invalidSignatureTokenReturns401() throws Exception {
        String badToken = signJwt(
                studentId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                "wrong-secret-key-that-is-also-at-least-32-bytes",
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + badToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenReturns401() throws Exception {
        String expired = signJwt(
                studentId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().minusSeconds(60),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongIssuerOrAudienceReturns401() throws Exception {
        String wrongIssuer = signJwt(
                studentId.toString(),
                "https://evil.supabase.co/auth/v1",
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + wrongIssuer))
                .andExpect(status().isUnauthorized());

        String wrongAudience = signJwt(
                studentId.toString(),
                TEST_ISSUER,
                "anon",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + wrongAudience))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unprovisionedOrInactiveProfileReturns401() throws Exception {
        String unprovisioned = signJwt(
                UUID.randomUUID().toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + unprovisioned))
                .andExpect(status().isForbidden());

        String inactive = signJwt(
                inactiveId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + inactive))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void jwtMetadataRoleIsIgnoredAndDatabaseRoleIsEnforced() throws Exception {
        String studentWithSpoofedMetadata = signJwt(
                studentId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of("role", "ADMIN")
        );

        mockMvc.perform(get("/api/v1/test/me")
                        .header("Authorization", "Bearer " + studentWithSpoofedMetadata))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("STUDENT"));

        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer " + studentWithSpoofedMetadata))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Forbidden"));

        mockMvc.perform(get("/api/v1/staff/test")
                        .header("Authorization", "Bearer " + studentWithSpoofedMetadata))
                .andExpect(status().isForbidden());
    }

    @Test
    void librarianAndAdminRoleBoundariesAreEnforced() throws Exception {
        String librarianToken = signJwt(
                librarianId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/staff/test")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("staff"));

        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/test/method-admin")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());

        String adminToken = signJwt(
                adminId.toString(),
                TEST_ISSUER,
                "authenticated",
                Instant.now().plusSeconds(300),
                TEST_SECRET,
                Map.of()
        );

        mockMvc.perform(get("/api/v1/admin/test")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("admin"));

        mockMvc.perform(get("/api/v1/test/method-admin")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scope").value("method-admin"));
    }

    @Test
    void corsAllowsConfiguredOriginAndRejectsUnknownOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));

        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    private static String signJwt(
            String subject,
            String issuer,
            String audience,
            Instant expiresAt,
            String secret,
            Map<String, Object> userMetadata
    ) throws JOSEException {
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .subject(subject)
                .issuer(issuer)
                .audience(audience)
                .issueTime(Date.from(Instant.now()))
                .expirationTime(Date.from(expiresAt));

        if (!userMetadata.isEmpty()) {
            claims.claim("user_metadata", userMetadata);
        }

        SignedJWT signedJWT = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims.build()
        );
        signedJWT.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return signedJWT.serialize();
    }
}
