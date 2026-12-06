package com.akili.api.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Workflows n8n appelés par le backend (le navigateur n'appelle plus n8n directement).
 *
 * @param quizWebhookUrl  URL du webhook « AkiliLM - Quiz Generation » (vide : génération indisponible)
 * @param sheetWebhookUrl URL du webhook « AkiliLM - Fiches de revision » (vide : fiches indisponibles)
 * @param authHeader     valeur de l'en-tête {@code Authorization}, identique au credential « Header Auth » de n8n
 * @param timeout        délai maximum d'une génération (le workflow répond quand le contenu est enregistré)
 */
@ConfigurationProperties(prefix = "akili.n8n")
public record N8nProperties(
        String quizWebhookUrl,
        String sheetWebhookUrl,
        String authHeader,
        @DefaultValue("180s") Duration timeout
) {
}
