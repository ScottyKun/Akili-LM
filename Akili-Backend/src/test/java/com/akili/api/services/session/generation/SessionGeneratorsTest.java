package com.akili.api.services.session.generation;

import com.akili.api.config.properties.SessionGenerationProperties;
import com.akili.api.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SessionGeneratorsTest {

    private final JsonMapper json = JsonMapper.builder().build();
    private final SessionGenerationRequest request = new SessionGenerationRequest(3, "4e", "Mathématiques",
            "Fonctions", "contenu du cours", "system prompt", "user prompt");

    @Test
    void openAiCompatibleSendsChatCompletionAndParsesMessageContent() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://localhost:11434/v1/chat/completions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer secret"))
                .andExpect(jsonPath("$.model").value("qwen2.5:7b"))
                .andExpect(jsonPath("$.response_format.type").value("json_schema"))
                .andExpect(jsonPath("$.response_format.json_schema.schema.required[1]").value("questions"))
                .andExpect(jsonPath("$.messages[1].content").value("user prompt"))
                .andRespond(withSuccess("""
                        {"choices": [{"message": {"role": "assistant",
                          "content": "{\\"title\\": \\"T\\", \\"questions\\": [{\\"type\\": \\"TRUE_FALSE\\", \\"prompt\\": \\"P\\", \\"correctOption\\": \\"true\\"}]}"}}]}
                        """, MediaType.APPLICATION_JSON));

        OpenAiCompatibleSessionGenerator generator = new OpenAiCompatibleSessionGenerator(builder,
                new SessionGenerationProperties.OpenAi("http://localhost:11434/v1/", "secret", "qwen2.5:7b", 0.4, "json_schema"), json);
        GeneratedSession quiz = generator.generate(request);

        assertThat(quiz.title()).isEqualTo("T");
        assertThat(quiz.questions()).hasSize(1);
        assertThat(generator.name()).isEqualTo("openai-compatible:qwen2.5:7b");
        server.verify();
    }

    @Test
    void n8nPostsTheDocumentedPayload() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://n8n.example.com/webhook/quiz"))
                .andExpect(header("Authorization", "shared-secret"))
                .andExpect(jsonPath("$.kind").value("SESSION"))
                .andExpect(jsonPath("$.grade").value("4e"))
                .andExpect(jsonPath("$.content").value("contenu du cours"))
                .andRespond(withSuccess("{\"title\": \"T\", \"questions\": []}", MediaType.APPLICATION_JSON));

        GeneratedSession quiz = new N8nSessionGenerator(builder,
                new SessionGenerationProperties.N8n("https://n8n.example.com/webhook/quiz", "shared-secret"), json).generate(request);

        assertThat(quiz.questions()).isEmpty();
        server.verify();
    }

    @Test
    void upstreamErrorBecomesBadGateway() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://api.mistral.ai/v1/chat/completions")).andRespond(withServerError());

        OpenAiCompatibleSessionGenerator generator = new OpenAiCompatibleSessionGenerator(builder,
                new SessionGenerationProperties.OpenAi("https://api.mistral.ai/v1", null, "mistral-small-latest", 0.4, "json_object"), json);

        assertThatThrownBy(() -> generator.generate(request))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("generation_failed");
    }

    @Test
    void responseFormatCanBeRelaxedOrOmitted() {
        assertThat(OpenAiCompatibleSessionGenerator.responseFormat("json_object")).containsEntry("type", "json_object");
        assertThat(OpenAiCompatibleSessionGenerator.responseFormat("none")).isNull();
        assertThat(OpenAiCompatibleSessionGenerator.responseFormat(null)).containsEntry("type", "json_schema");
    }

    @Test
    void unavailableGeneratorExplainsWhy() {
        UnavailableSessionGenerator generator = new UnavailableSessionGenerator();

        assertThat(generator.available()).isFalse();
        assertThatThrownBy(() -> generator.generate(request)).extracting("code").isEqualTo("generation_unavailable");
    }
}
