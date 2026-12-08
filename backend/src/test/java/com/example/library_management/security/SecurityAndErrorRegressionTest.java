package com.example.library_management.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.library_management.domain.Profile;
import com.example.library_management.domain.Role;
import com.example.library_management.repository.ProfileRepository;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.supabase.jwt-secret=test-only-hs256-secret-key-at-least-32-bytes-long",
        "app.supabase.jwt-issuer=https://test-project.supabase.co/auth/v1",
        "app.supabase.jwt-audience=authenticated",
        "app.overdue.scheduler-enabled=false"
})
class SecurityAndErrorRegressionTest {

    private static final String TEST_SECRET = "test-only-hs256-secret-key-at-least-32-bytes-long";
    private static final String TEST_ISSUER = "https://test-project.supabase.co/auth/v1";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProfileRepository profileRepository;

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

        profileRepository.deleteAll();
        admin = profileRepository.save(new Profile(UUID.randomUUID(), "admin@university.edu", "Admin", Role.ADMIN));
        librarian = profileRepository.save(new Profile(UUID.randomUUID(), "lib@university.edu", "Librarian", Role.LIBRARIAN));
        student = profileRepository.save(new Profile(UUID.randomUUID(), "stu@university.edu", "Student", Role.STUDENT));

        adminToken = signJwt(admin.getId(), admin.getEmail(), TEST_ISSUER, "authenticated", TEST_SECRET, 3600);
        librarianToken = signJwt(librarian.getId(), librarian.getEmail(), TEST_ISSUER, "authenticated", TEST_SECRET, 3600);
        studentToken = signJwt(student.getId(), student.getEmail(), TEST_ISSUER, "authenticated", TEST_SECRET, 3600);
    }

    @AfterEach
    void tearDown() {
        profileRepository.deleteAll();
    }

    @Test
    void invalidJwtVariantsAreRejectedWith401Json() throws Exception {
        String wrongSig = signJwt(student.getId(), student.getEmail(), TEST_ISSUER, "authenticated",
                "another-completely-different-secret-key-at-least-32-bytes", 3600);
        String expired = signJwt(student.getId(), student.getEmail(), TEST_ISSUER, "authenticated", TEST_SECRET, -60);
        String wrongIssuer = signJwt(student.getId(), student.getEmail(), "https://evil.example.com", "authenticated", TEST_SECRET, 3600);
        String wrongAud = signJwt(student.getId(), student.getEmail(), TEST_ISSUER, "anon", TEST_SECRET, 3600);

        for (String badToken : new String[]{wrongSig, expired, wrongIssuer, wrongAud, "not-a-jwt"}) {
            mockMvc.perform(get("/api/v1/me")
                            .header("Authorization", "Bearer " + badToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }
    }

    @Test
    void malformedPayloadsParamsAndSortFieldsReturn400JsonInsteadOf500() throws Exception {
        // Malformed JSON
        mockMvc.perform(post("/api/v1/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Invalid enum value in body
        mockMvc.perform(patch("/api/v1/admin/users/" + student.getId() + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Invalid enum value in query param
        mockMvc.perform(get("/api/v1/requests?status=UNKNOWN")
                        .header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Invalid sort property
        mockMvc.perform(get("/api/v1/books?sort=nonExistentField,asc")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void enforcesStrictRoleIsolationAcrossAdminLibrarianAndStudentEndpoints() throws Exception {
        // Student denied on staff/admin endpoints
        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/settings").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":7,\"maxActiveLoansPerStudent\":1,\"allowSelfRegistration\":true}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/staff/students").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());

        // Librarian denied on admin-only endpoints and student-only endpoints
        mockMvc.perform(get("/api/v1/admin/users").header("Authorization", "Bearer " + librarianToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/settings")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"defaultLoanDays\":7,\"maxActiveLoansPerStudent\":1,\"allowSelfRegistration\":true}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/requests")
                        .header("Authorization", "Bearer " + librarianToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void jwksDecoderSupportsEs256TokensIssuedBySupabase() throws Exception {
        ECKey ecJwk = new ECKeyGenerator(Curve.P_256)
                .keyID("test-es256-kid")
                .algorithm(JWSAlgorithm.ES256)
                .generate();
        String jwksJson = new JWKSet(ecJwk.toPublicJWK()).toString();
        String jwksUri = "https://test-project.supabase.co/auth/v1/.well-known/jwks.json";

        RestTemplate restTemplate = new RestTemplate();
        var server = org.springframework.test.web.client.MockRestServiceServer.createServer(restTemplate);
        server.expect(org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo(jwksUri))
                .andRespond(org.springframework.test.web.client.response.MockRestResponseCreators
                        .withSuccess(jwksJson, MediaType.APPLICATION_JSON));

        SupabaseJwtProperties props = new SupabaseJwtProperties(
                null,
                jwksUri,
                TEST_ISSUER,
                "authenticated",
                null
        );
        var decoder = new SupabaseJwtDecoderConfig().jwtDecoder(props, restTemplate);

        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(student.getId().toString())
                .issuer(TEST_ISSUER)
                .audience("authenticated")
                .claim("email", student.getEmail())
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(3600)))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.ES256).keyID("test-es256-kid").build(),
                claims
        );
        jwt.sign(new ECDSASigner(ecJwk));

        var decoded = decoder.decode(jwt.serialize());
        assertEquals(student.getId().toString(), decoded.getSubject());
        server.verify();
    }

    private String signJwt(
            UUID userId,
            String email,
            String issuer,
            String audience,
            String secret,
            long ttlSeconds
    ) throws JOSEException {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(userId.toString())
                .issuer(issuer)
                .audience(audience)
                .claim("email", email)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(ttlSeconds)))
                .build();

        SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        signedJWT.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return signedJWT.serialize();
    }
}
