package com.example.library_management.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties(prefix = "app.supabase")
public record SupabaseJwtProperties(
        String url,
        String jwksUri,
        String jwtIssuer,
        String jwtAudience,
        String jwtSecret
) {
    public String resolvedJwksUri() {
        if (StringUtils.hasText(jwksUri)) {
            return jwksUri.trim();
        }
        if (StringUtils.hasText(url)) {
            String base = url.trim().replaceAll("/+$", "");
            return base + "/auth/v1/.well-known/jwks.json";
        }
        return "";
    }

    public String resolvedIssuer() {
        if (StringUtils.hasText(jwtIssuer)) {
            return jwtIssuer.trim();
        }
        if (StringUtils.hasText(url)) {
            String base = url.trim().replaceAll("/+$", "");
            return base + "/auth/v1";
        }
        return "";
    }
}
