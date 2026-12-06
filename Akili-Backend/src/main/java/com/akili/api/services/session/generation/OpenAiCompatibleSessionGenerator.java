package com.akili.api.services.session.generation;

import com.akili.api.config.properties.SessionGenerationProperties;
import com.akili.api.exception.ApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Appel direct d'une API {@code /chat/completions} au format OpenAI. Le même code sert pour un modèle
 * open source auto-hébergé (Ollama, vLLM) comme pour une API hébergée (Mistral, OpenAI) : seule la config change.
 * <p>
 * Par défaut la sortie est contrainte par un schéma JSON ({@code response_format: json_schema}) : Ollama applique
 * alors une grammaire et le modèle ne peut plus produire autre chose qu'un objet {@code {title, questions}}, même
 * quand un long cours a fait déborder sa fenêtre de contexte.
 */
@Slf4j
public class OpenAiCompatibleSessionGenerator implements SessionGenerator {

    private final RestClient restClient;
    private final SessionGenerationProperties.OpenAi properties;
    private final JsonMapper jsonMapper;

    public OpenAiCompatibleSessionGenerator(RestClient.Builder builder, SessionGenerationProperties.OpenAi properties, JsonMapper jsonMapper) {
        this.restClient = builder.build();
        this.properties = properties;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String name() {
        return "openai-compatible:" + properties.model();
    }

    @Override
    public GeneratedSession generate(SessionGenerationRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", properties.model());
        payload.put("temperature", properties.temperature());
        Map<String, Object> responseFormat = responseFormat(properties.responseFormat());
        if (responseFormat != null) {
            payload.put("response_format", responseFormat);
        }
        payload.put("messages", List.of(
                Map.of("role", "system", "content", request.systemPrompt()),
                Map.of("role", "user", "content", request.userPrompt())
        ));
        String base = properties.baseUrl().endsWith("/")
                ? properties.baseUrl().substring(0, properties.baseUrl().length() - 1)
                : properties.baseUrl();
        try {
            RestClient.RequestBodySpec call = restClient.post()
                    .uri(base + "/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON);
            if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
                call = call.header("Authorization", "Bearer " + properties.apiKey());
            }
            String body = call.body(jsonMapper.writeValueAsString(payload)).retrieve().body(String.class);
            ChatCompletion completion = jsonMapper.readValue(body, ChatCompletion.class);
            Choice choice = completion.choices() == null || completion.choices().isEmpty() ? null : completion.choices().getFirst();
            String content = choice == null || choice.message() == null ? null : choice.message().content();
            if (choice != null && "length".equals(choice.finishReason())) {
                log.warn("LLM output cut at the token limit: increase the model context (OLLAMA_CONTEXT_LENGTH) "
                        + "or lower SESSION_MAX_CONTENT_CHARS");
            }
            if (completion.usage() != null) {
                log.debug("LLM usage: {} prompt tokens, {} completion tokens",
                        completion.usage().promptTokens(), completion.usage().completionTokens());
            }
            return GeneratedSessionParser.parse(jsonMapper, content);
        } catch (RestClientException e) {
            log.warn("LLM session generation failed (base URL, modèle ou délai à vérifier): {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "generation_failed",
                    "La génération a échoué, réessaie dans un instant");
        }
    }

    /** {@code null} : champ omis (certaines API refusent {@code response_format}). */
    static Map<String, Object> responseFormat(String mode) {
        String value = mode == null ? "json_schema" : mode.trim().toLowerCase(Locale.ROOT);
        return switch (value) {
            case "none", "" -> null;
            case "json_object" -> Map.of("type", "json_object");
            default -> Map.of("type", "json_schema", "json_schema", Map.of(
                    "name", "revision_session",
                    "strict", false,
                    "schema", SESSION_SCHEMA));
        };
    }

    /** Schéma de la séance : mêmes champs que {@link GeneratedSession}, le contenu reste validé par le sanitizer. */
    static final Map<String, Object> SESSION_SCHEMA = Map.of(
            "type", "object",
            "required", List.of("title", "questions"),
            "properties", Map.of(
                    "title", Map.of("type", "string"),
                    "questions", Map.of(
                            "type", "array",
                            "minItems", 1,
                            "items", Map.of(
                                    "type", "object",
                                    "required", List.of("type", "prompt", "hint", "explanation"),
                                    "properties", Map.of(
                                            "type", Map.of("type", "string",
                                                    "enum", List.of("MULTIPLE_CHOICE", "TRUE_FALSE", "SHORT_ANSWER")),
                                            "prompt", Map.of("type", "string"),
                                            "options", Map.of("type", "array", "items", Map.of(
                                                    "type", "object",
                                                    "required", List.of("key", "text"),
                                                    "properties", Map.of(
                                                            "key", Map.of("type", "string"),
                                                            "text", Map.of("type", "string")))),
                                            "correctOption", Map.of("type", "string"),
                                            "acceptedAnswers", Map.of("type", "array", "items", Map.of("type", "string")),
                                            "hint", Map.of("type", "string"),
                                            "explanation", Map.of("type", "string"))))));

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatCompletion(List<Choice> choices, Usage usage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message, @JsonProperty("finish_reason") String finishReason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Usage(@JsonProperty("prompt_tokens") Integer promptTokens,
                 @JsonProperty("completion_tokens") Integer completionTokens) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String content) {
    }
}
