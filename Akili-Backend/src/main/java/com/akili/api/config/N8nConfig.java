package com.akili.api.config;

import com.akili.api.config.properties.N8nProperties;
import com.akili.api.services.n8n.N8nWorkflowClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;

/** Client HTTP vers les workflows n8n, avec le délai de génération configuré. */
@Slf4j
@Configuration
@EnableConfigurationProperties(N8nProperties.class)
public class N8nConfig {

    @Bean
    N8nWorkflowClient n8nWorkflowClient(N8nProperties properties, JsonMapper jsonMapper) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(properties.timeout());
        if (properties.quizWebhookUrl() == null || properties.quizWebhookUrl().isBlank()) {
            log.info("n8n quiz webhook not configured (N8N_QUIZ_WEBHOOK_URL): quiz generation unavailable");
        }
        if (properties.sheetWebhookUrl() == null || properties.sheetWebhookUrl().isBlank()) {
            log.info("n8n revision sheet webhook not configured (N8N_SHEET_WEBHOOK_URL): revision sheets unavailable");
        }
        if (properties.authHeader() == null || properties.authHeader().isBlank()) {
            log.warn("N8N_AUTH_HEADER is empty: n8n webhooks protected by Header Auth will refuse the calls");
        }
        return new N8nWorkflowClient(RestClient.builder().requestFactory(factory).build(), properties, jsonMapper);
    }
}
