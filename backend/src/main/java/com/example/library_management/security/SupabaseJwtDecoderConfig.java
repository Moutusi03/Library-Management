package com.example.library_management.security;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestOperations;

@Configuration
@EnableConfigurationProperties(SupabaseJwtProperties.class)
public class SupabaseJwtDecoderConfig {

    @Bean
    public JwtDecoder jwtDecoder(SupabaseJwtProperties properties) {
        return jwtDecoder(properties, null);
    }

    JwtDecoder jwtDecoder(SupabaseJwtProperties properties, RestOperations restOperations) {
        NimbusJwtDecoder decoder = buildDecoder(properties, restOperations);
        if (decoder == null) {
            return token -> {
                throw new BadJwtException("Supabase JWT verification is not configured");
            };
        }
        decoder.setJwtValidator(buildValidator(properties));
        return decoder;
    }

    private NimbusJwtDecoder buildDecoder(SupabaseJwtProperties properties, RestOperations restOperations) {
        if (StringUtils.hasText(properties.jwtSecret())) {
            SecretKey key = new SecretKeySpec(
                    properties.jwtSecret().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            return NimbusJwtDecoder.withSecretKey(key)
                    .macAlgorithm(MacAlgorithm.HS256)
                    .build();
        }

        String jwksUri = properties.resolvedJwksUri();
        if (StringUtils.hasText(jwksUri)) {
            var builder = NimbusJwtDecoder.withJwkSetUri(jwksUri)
                    .jwsAlgorithms(algorithms -> {
                        algorithms.add(SignatureAlgorithm.ES256);
                        algorithms.add(SignatureAlgorithm.RS256);
                    });
            if (restOperations != null) {
                builder.restOperations(restOperations);
            }
            return builder.build();
        }

        return null;
    }

    static OAuth2TokenValidator<Jwt> buildValidator(SupabaseJwtProperties properties) {
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(new JwtTimestampValidator());

        String issuer = properties.resolvedIssuer();
        if (StringUtils.hasText(issuer)) {
            validators.add(new JwtIssuerValidator(issuer));
        }

        if (StringUtils.hasText(properties.jwtAudience())) {
            String expectedAudience = properties.jwtAudience().trim();
            validators.add(jwt -> {
                List<String> audiences = jwt.getAudience();
                if (audiences != null && audiences.contains(expectedAudience)) {
                    return OAuth2TokenValidatorResult.success();
                }
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "Missing required audience", null)
                );
            });
        }

        return new DelegatingOAuth2TokenValidator<>(validators);
    }
}
