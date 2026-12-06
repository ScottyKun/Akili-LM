package com.akili.api.services.supabase;

import com.akili.api.config.properties.SupabaseProperties;
import com.akili.api.exception.ApiException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
public class SupabaseRestClient implements SupabaseDataClient {

    private final RestClient restClient;
    private final SupabaseProperties properties;
    private final JsonMapper jsonMapper;

    public SupabaseRestClient(RestClient.Builder builder, SupabaseProperties properties, JsonMapper jsonMapper) {
        this.restClient = builder.build();
        this.properties = properties;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Optional<Course> findCourse(String accessToken, UUID notebookId) {
        NotebookRow[] rows = jsonMapper.readValue(
                get("/notebooks?select=id,title,subject_code&id=eq." + notebookId, accessToken), NotebookRow[].class);
        return Arrays.stream(rows).findFirst().map(r -> new Course(r.id(), r.title(), r.subjectCode()));
    }

    @Override
    public List<CourseSource> findSources(String accessToken, UUID notebookId) {
        // Toute source dont le texte est déjà en base, sauf échec : un texte collé a son contenu dès la création
        // (statut « processing » tant que n8n n'est pas passé), un PDF seulement après extraction par n8n.
        SourceRow[] rows = jsonMapper.readValue(get("/sources?select=title,content,summary&notebook_id=eq." + notebookId
                + "&processing_status=neq.failed&order=created_at.asc", accessToken), SourceRow[].class);
        return Arrays.stream(rows)
                .map(r -> new CourseSource(r.title(), isBlank(r.content()) ? r.summary() : r.content()))
                .filter(s -> !isBlank(s.content()))
                .toList();
    }

    @Override
    public Optional<Quiz> findQuiz(String accessToken, UUID quizId) {
        QuizRow[] rows = jsonMapper.readValue(get("/quizzes?select=id,title,notebook_id&id=eq." + quizId, accessToken), QuizRow[].class);
        return Arrays.stream(rows).findFirst().map(r -> new Quiz(r.id(), r.title(), r.notebookId()));
    }

    @Override
    public List<QuizQuestion> findQuizQuestions(String accessToken, UUID quizId) {
        JsonNode rows = jsonMapper.readTree(get("/quiz_questions?select=id,question_number,question_text,question_type,options,"
                + "correct_answer,hint,explanation,points&quiz_id=eq." + quizId + "&order=question_number.asc", accessToken));
        List<QuizQuestion> questions = new ArrayList<>();
        for (JsonNode row : rows) {
            questions.add(new QuizQuestion(
                    UUID.fromString(row.path("id").asString()),
                    row.path("question_number").asInt(questions.size() + 1),
                    row.path("question_text").asString(""),
                    row.path("question_type").asString("multiple_choice"),
                    options(row.path("options")),
                    row.path("correct_answer").asString(""),
                    nullable(row.path("hint")),
                    nullable(row.path("explanation")),
                    row.path("points").asInt(1)));
        }
        return questions;
    }

    @Override
    public void insertQuizAttempt(String accessToken, QuizAttemptRow attempt) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("quiz_id", attempt.quizId());
        body.put("user_id", attempt.userId());
        body.put("status", "completed");
        body.put("score", attempt.score());
        body.put("total_points", attempt.totalPoints());
        body.put("percentage", attempt.percentage());
        body.put("answers", attempt.answers());
        body.put("started_at", attempt.startedAt().toString());
        body.put("completed_at", attempt.completedAt().toString());
        body.put("time_spent_seconds", attempt.timeSpentSeconds());
        call(() -> restClient.post()
                .uri(URI.create(properties.restUrl() + "/quiz_attempts"))
                .contentType(MediaType.APPLICATION_JSON)
                .header("apikey", requireKey())
                .header("Authorization", "Bearer " + accessToken)
                .header("Prefer", "return=minimal")
                .body(jsonMapper.writeValueAsString(body))
                .retrieve()
                .toBodilessEntity(), "/quiz_attempts");
    }

    /** Options stockées en tableau JSON ou (anciennes versions) en texte JSON. */
    private List<Option> options(JsonNode node) {
        JsonNode array = node.isString() ? jsonMapper.readTree(node.asString()) : node;
        List<Option> options = new ArrayList<>();
        for (JsonNode option : array) {
            options.add(new Option(option.path("id").asString(""), option.path("text").asString("")));
        }
        return options;
    }

    private String get(String pathAndQuery, String accessToken) {
        String body = call(() -> restClient.get()
                .uri(URI.create(properties.restUrl() + pathAndQuery))
                .accept(MediaType.APPLICATION_JSON)
                .header("apikey", requireKey())
                .header("Authorization", "Bearer " + accessToken)
                .retrieve()
                .body(String.class), pathAndQuery);
        return body == null ? "[]" : body;
    }

    private <T> T call(java.util.function.Supplier<T> request, String path) {
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            if (e.getStatusCode().value() == 401) {
                throw ApiException.unauthorized("Session expirée, reconnecte-toi");
            }
            log.warn("Supabase REST error {} on {}: {}", e.getStatusCode().value(), path.split("\\?")[0], e.getResponseBodyAsString());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "supabase_unavailable", "Supabase ne répond pas correctement pour le moment");
        } catch (RestClientException e) {
            log.warn("Supabase REST unreachable: {}", e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY, "supabase_unavailable", "Supabase ne répond pas pour le moment");
        }
    }

    private String requireKey() {
        if (!properties.hasPublishableKey()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "configuration_missing",
                    "Accès aux cours indisponible : SUPABASE_PUBLISHABLE_KEY n'est pas configurée sur le backend");
        }
        return properties.publishableKey();
    }

    private static String nullable(JsonNode node) {
        return node == null || node.isNull() || node.isMissingNode() || node.asString("").isBlank() ? null : node.asString();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record NotebookRow(UUID id, String title, @JsonProperty("subject_code") String subjectCode) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record SourceRow(String title, String content, String summary) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record QuizRow(UUID id, String title, @JsonProperty("notebook_id") UUID notebookId) {
    }
}
