package com.akili.api.security;

import com.akili.api.exception.ApiException;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * Utilisateur à l'origine de la requête, tiré du JWT Supabase.
 */
public record AuthenticatedUser(
        UUID id,
        String email,
        String role,
        boolean anonymous,
        boolean admin,
        Map<String, Object> userMetadata,
        String accessToken
) {

    public static final String ADMIN_ROLE = "admin";

    public static AuthenticatedUser from(Jwt jwt) {
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw ApiException.unauthorized("Token sans identifiant utilisateur valide");
        }
        Map<String, Object> metadata = jwt.getClaimAsMap("user_metadata");
        return new AuthenticatedUser(
                id,
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("role"),
                Boolean.TRUE.equals(jwt.getClaimAsBoolean("is_anonymous")),
                hasAdminRole(jwt),
                metadata == null ? Map.of() : metadata,
                jwt.getTokenValue()
        );
    }

    /** Valeur texte d'un champ de {@code user_metadata}, ou null. */
    public String metadataString(String key) {
        Object value = userMetadata.get(key);
        return value instanceof String text && !text.isBlank() ? text.trim() : null;
    }

    private static boolean hasAdminRole(Jwt jwt) {
        Map<String, Object> appMetadata = jwt.getClaimAsMap("app_metadata");
        return appMetadata != null
                && appMetadata.get("roles") instanceof Collection<?> roles
                && roles.contains(ADMIN_ROLE);
    }

    /** Le token ne doit jamais apparaître dans les logs. */
    @Override
    public String toString() {
        return "AuthenticatedUser[id=" + id + ", admin=" + admin + "]";
    }
}
