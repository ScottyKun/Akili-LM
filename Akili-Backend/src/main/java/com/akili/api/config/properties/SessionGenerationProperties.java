package com.akili.api.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Génération des séances de révision par le backend (les quiz du Studio passent par l'Edge Function generate-quiz).
 *
 * @param generator       {@code none} (désactivée), {@code n8n} (webhook) ou {@code openai-compatible}
 *                        (OpenAI, Mistral, Ollama, vLLM… : toute API {@code /chat/completions})
 * @param maxContentChars longueur maximale du cours envoyée au modèle (coût et fenêtre de contexte)
 * @param timeout         délai maximum d'une génération
 * @param maxAttempts     nombre d'essais quand la réponse du modèle est inexploitable (les petits modèles locaux
 *                        dérivent parfois du format : un second essai suffit souvent)
 */
@ConfigurationProperties(prefix = "akili.generation")
public record SessionGenerationProperties(
        @DefaultValue("none") String generator,
        @DefaultValue("30000") int maxContentChars,
        @DefaultValue("180s") Duration timeout,
        @DefaultValue("2") int maxAttempts,
        @DefaultValue N8n n8n,
        @DefaultValue OpenAi openai
) {

    /**
     * @param webhookUrl URL du webhook n8n (nœud « Respond to Webhook » qui renvoie le JSON de la séance)
     * @param authHeader valeur envoyée dans l'en-tête {@code Authorization} (même principe que les Edge Functions)
     */
    public record N8n(String webhookUrl, String authHeader) {
    }

    /**
     * @param baseUrl        ex. {@code http://localhost:11434/v1} (Ollama), {@code https://api.mistral.ai/v1}
     * @param apiKey         facultatif pour un modèle local
     * @param responseFormat {@code json_schema} (sortie contrainte par le schéma : Ollama ≥ 0.5, OpenAI, Mistral),
     *                       {@code json_object} (JSON libre) ou {@code none} (aucune contrainte, pour les API qui refusent le champ)
     */
    public record OpenAi(String baseUrl, String apiKey, @DefaultValue("mistral-small-latest") String model,
                         @DefaultValue("0.4") double temperature,
                         @DefaultValue("json_schema") String responseFormat) {
    }
}
