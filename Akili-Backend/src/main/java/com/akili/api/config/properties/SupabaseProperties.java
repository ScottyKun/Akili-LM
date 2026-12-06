package com.akili.api.config.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Paramètres du projet Supabase dont on vérifie les JWT.
 *
 * @param url         URL du projet, ex. {@code https://<ref>.supabase.co} ou {@code http://127.0.0.1:54321} en local
 * @param jwtSecret   secret « legacy » HS256 (optionnel) ; vide si le projet n'utilise que des signing keys asymétriques
 * @param jwtAudience audience attendue dans le claim {@code aud} (Supabase : {@code authenticated})
 * @param publishableKey clé publique du projet ({@code sb_publishable_…}, ex-clé anon), exigée par la passerelle
 *                       Supabase pour lire les cours de l'élève via l'API REST. Jamais la clé secrète.
 */
@Validated
@ConfigurationProperties(prefix = "akili.supabase")
public record SupabaseProperties(
        @NotBlank String url,
        String jwtSecret,
        @DefaultValue("authenticated") @NotBlank String jwtAudience,
        String publishableKey
) {

    /** Émetteur des JWT : {@code <url>/auth/v1}. */
    public String issuer() {
        String base = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
        return base + "/auth/v1";
    }

    /** Clés publiques des signing keys asymétriques. */
    public String jwkSetUri() {
        return issuer() + "/.well-known/jwks.json";
    }

    /** URL de base de l'API REST (PostgREST). */
    public String restUrl() {
        return issuer().replace("/auth/v1", "/rest/v1");
    }

    public boolean hasPublishableKey() {
        return publishableKey != null && !publishableKey.isBlank();
    }

    public boolean hasJwtSecret() {
        return jwtSecret != null && !jwtSecret.isBlank();
    }
}
