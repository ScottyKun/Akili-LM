package com.akili.api.security;

import com.akili.api.config.properties.SupabaseProperties;
import com.nimbusds.jose.Algorithm;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jwt.JWTParser;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Vérifie les access tokens émis par Supabase Auth.
 */
public final class SupabaseJwtDecoder implements JwtDecoder {

    private final JwtDecoder asymmetricDecoder;
    private final JwtDecoder hmacDecoder; // null si aucun secret legacy n'est configuré

    SupabaseJwtDecoder(JwtDecoder asymmetricDecoder, JwtDecoder hmacDecoder) {
        this.asymmetricDecoder = Objects.requireNonNull(asymmetricDecoder);
        this.hmacDecoder = hmacDecoder;
    }

    public static SupabaseJwtDecoder from(SupabaseProperties properties) {
        OAuth2TokenValidator<Jwt> validator = validator(properties.issuer(), properties.jwtAudience());

        NimbusJwtDecoder jwks = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri())
                .jwsAlgorithms(algorithms -> {
                    algorithms.add(SignatureAlgorithm.ES256);
                    algorithms.add(SignatureAlgorithm.RS256);
                })
                .build();
        jwks.setJwtValidator(validator);

        NimbusJwtDecoder hmac = null;
        if (properties.hasJwtSecret()) {
            SecretKeySpec key = new SecretKeySpec(properties.jwtSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            hmac = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
            hmac.setJwtValidator(validator);
        }
        return new SupabaseJwtDecoder(jwks, hmac);
    }

    /** Règles communes à tous les tokens, quelle que soit la signature. */
    static OAuth2TokenValidator<Jwt> validator(String issuer, String audience) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience)),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, SupabaseJwtDecoder::isUuid)
        );
    }

    @Override
    public Jwt decode(String token) throws JwtException {
        if (JWSAlgorithm.HS256.getName().equals(algorithmOf(token))) {
            if (hmacDecoder == null) {
                throw new BadJwtException("HS256 tokens are not accepted: no Supabase JWT secret configured");
            }
            return hmacDecoder.decode(token);
        }
        return asymmetricDecoder.decode(token);
    }

    private static String algorithmOf(String token) {
        try {
            Algorithm algorithm = JWTParser.parse(token).getHeader().getAlgorithm();
            if (algorithm == null || Algorithm.NONE.equals(algorithm)) {
                throw new BadJwtException("Unsigned tokens are not accepted");
            }
            return algorithm.getName();
        } catch (ParseException e) {
            throw new BadJwtException("Malformed token", e);
        }
    }

    private static boolean isUuid(String value) {
        if (value == null) {
            return false;
        }
        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
