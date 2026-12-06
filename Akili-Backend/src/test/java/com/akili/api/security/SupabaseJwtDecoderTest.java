package com.akili.api.security;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.PlainJWT;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SupabaseJwtDecoderTest {

    private static final String ISSUER = "http://127.0.0.1:54321/auth/v1";
    private static final String AUDIENCE = "authenticated";
    private static final String SECRET = "super-secret-jwt-token-with-at-least-32-characters-long";
    private static final UUID USER_ID = UUID.randomUUID();

    private static KeyPair rsaKeys;

    private NimbusJwtDecoder rsaDecoder;
    private NimbusJwtDecoder hmacDecoder;
    private SupabaseJwtDecoder decoder;

    @BeforeAll
    static void generateKeys() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        rsaKeys = generator.generateKeyPair();
    }

    @BeforeEach
    void setUp() {
        OAuth2TokenValidator<Jwt> validator = SupabaseJwtDecoder.validator(ISSUER, AUDIENCE);

        // Le décodeur JWKS réel est remplacé par une clé publique RSA locale : même chemin « asymétrique ».
        rsaDecoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) rsaKeys.getPublic()).build();
        rsaDecoder.setJwtValidator(validator);

        hmacDecoder = NimbusJwtDecoder
                .withSecretKey(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        hmacDecoder.setJwtValidator(validator);

        decoder = new SupabaseJwtDecoder(rsaDecoder, hmacDecoder);
    }

    @Test
    void acceptsValidHs256Token() throws Exception {
        Jwt jwt = decoder.decode(hs256(validClaims().build(), SECRET));

        assertThat(jwt.getSubject()).isEqualTo(USER_ID.toString());
        assertThat(jwt.getClaimAsString("email")).isEqualTo("eleve@example.com");
    }

    @Test
    void acceptsValidRs256Token() throws Exception {
        Jwt jwt = decoder.decode(rs256(validClaims().build()));

        assertThat(jwt.getSubject()).isEqualTo(USER_ID.toString());
    }

    @Test
    void rejectsHs256WhenNoSecretConfigured() throws Exception {
        SupabaseJwtDecoder asymmetricOnly = new SupabaseJwtDecoder(rsaDecoder, null);
        String token = hs256(validClaims().build(), SECRET);

        assertThatThrownBy(() -> asymmetricOnly.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() throws Exception {
        String token = hs256(validClaims().build(), "another-secret-that-is-long-enough-for-hs256!!");

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        String token = hs256(validClaims().issuer("https://evil.example.com/auth/v1").build(), SECRET);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsWrongAudience() throws Exception {
        String token = hs256(validClaims().audience("anon").build(), SECRET);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        Instant past = Instant.now().minus(10, ChronoUnit.MINUTES);
        String token = hs256(validClaims().expirationTime(Date.from(past)).build(), SECRET);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsSubjectThatIsNotAUuid() throws Exception {
        String token = hs256(validClaims().subject("service_role").build(), SECRET);

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsUnsignedToken() {
        String token = new PlainJWT(validClaims().build()).serialize();

        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsMalformedToken() {
        assertThatThrownBy(() -> decoder.decode("not-a-jwt")).isInstanceOf(JwtException.class);
    }

    private static JWTClaimsSet.Builder validClaims() {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject(USER_ID.toString())
                .audience(AUDIENCE)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plus(1, ChronoUnit.HOURS)))
                .claim("role", "authenticated")
                .claim("email", "eleve@example.com");
    }

    private static String hs256(JWTClaimsSet claims, String secret) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new MACSigner(secret.getBytes(StandardCharsets.UTF_8)));
        return jwt.serialize();
    }

    private static String rs256(JWTClaimsSet claims) throws Exception {
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).keyID("test-key").build(), claims);
        jwt.sign(new RSASSASigner(rsaKeys.getPrivate()));
        return jwt.serialize();
    }
}
