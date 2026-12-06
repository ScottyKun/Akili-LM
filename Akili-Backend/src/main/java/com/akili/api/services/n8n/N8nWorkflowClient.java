package com.akili.api.services.n8n;

import com.akili.api.config.properties.N8nProperties;
import com.akili.api.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Appel d'un webhook n8n par le backend. Le secret partagé ({@code Authorization}) n'existe que côté serveur :
 * le navigateur ne peut pas appeler n8n en se faisant passer pour un autre élève.
 * <p>
 * Erreurs : n8n injoignable (connexion refusée, délai, tunnel ngrok hors ligne → 404) = 503
 * {@code generation_unavailable} ; workflow en échec = 502 {@code generation_failed}.
 */
@Slf4j
public class N8nWorkflowClient {

    private final RestClient restClient;
    private final N8nProperties properties;
    private final JsonMapper jsonMapper;

    public N8nWorkflowClient(RestClient restClient, N8nProperties properties, JsonMapper jsonMapper) {
        this.restClient = restClient;
        this.properties = properties;
        this.jsonMapper = jsonMapper;
    }

    public boolean isConfigured(String webhookUrl) {
        return webhookUrl != null && !webhookUrl.isBlank();
    }

    public JsonNode post(String webhookUrl, Map<String, Object> payload) {
        if (!isConfigured(webhookUrl)) {
            throw unavailable();
        }
        try {
            RestClient.RequestBodySpec call = restClient.post()
                    .uri(webhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON);
            if (properties.authHeader() != null && !properties.authHeader().isBlank()) {
                call = call.header("Authorization", properties.authHeader());
            }
            String body = call.body(jsonMapper.writeValueAsString(payload)).retrieve().body(String.class);
            return jsonMapper.readTree(body == null || body.isBlank() ? "{}" : body);
        } catch (ResourceAccessException | HttpClientErrorException.NotFound e) {
            log.warn("n8n unreachable ({}): {}", webhookUrl, e.getMessage());
            throw unavailable();
        } catch (HttpClientErrorException.Unauthorized | HttpClientErrorException.Forbidden e) {
            log.error("n8n refused the shared secret (check N8N_AUTH_HEADER and the Header Auth credential)");
            throw failed();
        } catch (RestClientException | JacksonException e) {
            log.warn("n8n workflow failed: {}", e.getMessage());
            throw failed();
        }
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "generation_unavailable", "Cette fonction sera bientôt disponible");
    }

    private static ApiException failed() {
        return new ApiException(HttpStatus.BAD_GATEWAY, "generation_failed", "La génération a échoué, réessaie dans un instant");
    }
}
