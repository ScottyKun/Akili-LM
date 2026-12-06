package com.akili.api.services.session.generation;

import com.akili.api.config.properties.SessionGenerationProperties;
import com.akili.api.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Génération déléguée à un workflow n8n : même principe que les Edge Functions existantes
 * (webhook + en-tête d'autorisation partagé). Contrat décrit dans docs/generation-quiz.md.
 */
@Slf4j
public class N8nSessionGenerator implements SessionGenerator {

    private final RestClient restClient;
    private final SessionGenerationProperties.N8n properties;
    private final JsonMapper jsonMapper;

    public N8nSessionGenerator(RestClient.Builder builder, SessionGenerationProperties.N8n properties, JsonMapper jsonMapper) {
        this.restClient = builder.build();
        this.properties = properties;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public String name() {
        return "n8n";
    }

    @Override
    public GeneratedSession generate(SessionGenerationRequest request) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("kind", "SESSION");
        payload.put("questionCount", request.questionCount());
        payload.put("language", "fr");
        payload.put("grade", request.gradeLabel());
        payload.put("subject", request.subjectLabel());
        payload.put("courseTitle", request.courseTitle());
        payload.put("content", request.content());
        payload.put("systemPrompt", request.systemPrompt());
        payload.put("userPrompt", request.userPrompt());
        try {
            RestClient.RequestBodySpec call = restClient.post()
                    .uri(properties.webhookUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON);
            if (properties.authHeader() != null && !properties.authHeader().isBlank()) {
                call = call.header("Authorization", properties.authHeader());
            }
            String body = call.body(jsonMapper.writeValueAsString(payload)).retrieve().body(String.class);
            return GeneratedSessionParser.parse(jsonMapper, body);
        } catch (RestClientException e) {
            log.warn("n8n session generation failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "generation_failed",
                    "La génération a échoué, réessaie dans un instant");
        }
    }
}
