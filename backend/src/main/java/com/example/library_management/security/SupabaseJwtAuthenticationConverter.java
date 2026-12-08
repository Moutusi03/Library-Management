package com.example.library_management.security;

import com.example.library_management.domain.Profile;
import com.example.library_management.repository.ProfileRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Resolves the trusted {@link Profile} and role authority from PostgreSQL using
 * the verified JWT subject UUID. Client/JWT metadata roles are never trusted.
 */
@Component
public class SupabaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final ProfileRepository profileRepository;

    public SupabaseJwtAuthenticationConverter(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String subject = jwt.getSubject();
        if (!StringUtils.hasText(subject)) {
            throw new InvalidBearerTokenException("Token subject is missing");
        }

        UUID userId;
        try {
            userId = UUID.fromString(subject);
        } catch (IllegalArgumentException ex) {
            throw new InvalidBearerTokenException("Token subject is not a valid UUID", ex);
        }

        var metadata = jwt.getClaimAsMap("user_metadata");
        String metaFullName = metadata != null && metadata.get("full_name") instanceof String s ? s : null;
        String metaStudentId = metadata != null && metadata.get("student_id") instanceof String s ? s : null;

        Profile profile = profileRepository.findById(userId).orElse(null);
        if (profile == null) {
            AuthenticatedUser unprovisioned = new AuthenticatedUser(
                    userId,
                    jwt.getClaimAsString("email"),
                    null,
                    false,
                    metaFullName,
                    metaStudentId
            );
            return new UsernamePasswordAuthenticationToken(
                    unprovisioned,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_UNPROVISIONED"))
            );
        }

        if (!profile.isActive()) {
            throw new InvalidBearerTokenException("User account is inactive");
        }

        AuthenticatedUser principal = new AuthenticatedUser(
                profile.getId(),
                profile.getEmail(),
                profile.getRole(),
                profile.isActive()
        );

        return new UsernamePasswordAuthenticationToken(
                principal,
                jwt,
                List.of(new SimpleGrantedAuthority(profile.getRole().asAuthority()))
        );
    }
}
