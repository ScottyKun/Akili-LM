package com.akili.api.config;

import com.akili.api.config.properties.SessionGenerationProperties;
import com.akili.api.config.properties.SupabaseProperties;
import com.akili.api.services.session.generation.N8nSessionGenerator;
import com.akili.api.services.session.generation.OpenAiCompatibleSessionGenerator;
import com.akili.api.services.session.generation.SessionGenerator;
import com.akili.api.services.session.generation.UnavailableSessionGenerator;
import com.akili.api.services.supabase.SupabaseDataClient;
import com.akili.api.services.supabase.SupabaseRestClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;

/** Choix du générateur de séances ({@code akili.generation.generator}) et clients HTTP sortants, avec délais maîtrisés. */
@Slf4j
@Configuration
@EnableConfigurationProperties(SessionGenerationProperties.class)
public class SessionGenerationConfig {

    @Bean
    SessionGenerator sessionGenerator(SessionGenerationProperties properties, JsonMapper jsonMapper) {
        String provider = properties.generator() == null ? "none" : properties.generator().trim().toLowerCase();
        SessionGenerator generator = switch (provider) {
            case "n8n" -> {
                require(properties.n8n().webhookUrl(), "akili.generation.n8n.webhook-url (SESSION_N8N_WEBHOOK_URL)");
                yield new N8nSessionGenerator(builder(properties.timeout()), properties.n8n(), jsonMapper);
            }
            case "openai-compatible" -> {
                require(properties.openai().baseUrl(), "akili.generation.openai.base-url (SESSION_LLM_BASE_URL)");
                yield new OpenAiCompatibleSessionGenerator(builder(properties.timeout()), properties.openai(), jsonMapper);
            }
            case "none" -> new UnavailableSessionGenerator();
            default -> throw new IllegalStateException(
                    "akili.generation.generator inconnu : " + provider + " (attendu : none, n8n, openai-compatible)");
        };
        log.info("Session generator: {} (timeout {})", generator.name(), properties.timeout());
        return generator;
    }

    @Bean
    SupabaseDataClient supabaseDataClient(SupabaseProperties properties, JsonMapper jsonMapper) {
        return new SupabaseRestClient(builder(Duration.ofSeconds(15)), properties, jsonMapper);
    }

    private static RestClient.Builder builder(Duration readTimeout) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(readTimeout);
        return RestClient.builder().requestFactory(factory);
    }

    private static void require(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Configuration manquante : " + property);
        }
    }
}
