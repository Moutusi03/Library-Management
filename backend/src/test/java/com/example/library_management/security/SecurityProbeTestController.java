package com.example.library_management.security;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SecurityProbeTestController {

    @GetMapping("/api/v1/test/me")
    public Map<String, Object> me(@AuthenticationPrincipal AuthenticatedUser user) {
        return Map.of(
                "id", user.id().toString(),
                "email", user.email(),
                "role", user.role().name()
        );
    }

    @GetMapping("/api/v1/staff/test")
    public Map<String, String> staffEndpoint() {
        return Map.of("scope", "staff");
    }

    @GetMapping("/api/v1/admin/test")
    public Map<String, String> adminEndpoint() {
        return Map.of("scope", "admin");
    }

    @GetMapping("/api/v1/test/method-admin")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> methodAdminEndpoint() {
        return Map.of("scope", "method-admin");
    }
}
