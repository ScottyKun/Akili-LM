package com.akili.api.services.supabase;

import com.akili.api.config.properties.SupabaseProperties;
import com.akili.api.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SupabaseRestClientTest {

    private static final UUID NOTEBOOK = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID QUIZ = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final String REST = "http://127.0.0.1:54321/rest/v1";
    private final SupabaseProperties properties = new SupabaseProperties("http://127.0.0.1:54321", null, "authenticated", "sb_publishable_x");
    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void readsCourseAndSourcesWithTheStudentTokenSoThatRlsApplies() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(REST + "/notebooks?select=id,title,subject_code&id=eq." + NOTEBOOK))
                .andExpect(header("apikey", "sb_publishable_x"))
                .andExpect(header("Authorization", "Bearer student-token"))
                .andRespond(withSuccess("[{\"id\": \"" + NOTEBOOK + "\", \"title\": \"Fonctions\", \"subject_code\": \"mathematiques\"}]",
                        MediaType.APPLICATION_JSON));
        server.expect(requestTo(REST + "/sources?select=title,content,summary&notebook_id=eq." + NOTEBOOK
                        + "&processing_status=neq.failed&order=created_at.asc"))
                .andRespond(withSuccess("[{\"title\": \"Chap 1\", \"content\": \"texte\"}, {\"title\": \"Vide\", \"content\": null, \"summary\": \"\"}]",
                        MediaType.APPLICATION_JSON));

        SupabaseRestClient client = new SupabaseRestClient(builder, properties, json);

        assertThat(client.findCourse("student-token", NOTEBOOK)).get()
                .extracting(SupabaseDataClient.Course::subjectCode).isEqualTo("mathematiques");
        assertThat(client.findSources("student-token", NOTEBOOK)).extracting(SupabaseDataClient.CourseSource::title)
                .containsExactly("Chap 1");
        server.verify();
    }

    @Test
    void readsStudioQuizQuestionsWhateverTheOptionsEncoding() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(REST + "/quiz_questions?select=id,question_number,question_text,question_type,options,"
                        + "correct_answer,hint,explanation,points&quiz_id=eq." + QUIZ + "&order=question_number.asc"))
                .andRespond(withSuccess("""
                        [{"id": "11111111-1111-1111-1111-111111111111", "question_number": 1, "question_text": "Q1",
                          "question_type": "multiple_choice", "options": [{"id": "a", "text": "Paris"}, {"id": "b", "text": "Lyon"}],
                          "correct_answer": "a", "hint": null, "explanation": "Capitale", "points": 2},
                         {"id": "22222222-2222-2222-2222-222222222222", "question_number": 2, "question_text": "Q2",
                          "question_type": "true_false", "options": "[{\\"id\\": \\"true\\", \\"text\\": \\"Vrai\\"}]",
                          "correct_answer": "true", "hint": "", "explanation": null, "points": null}]
                        """, MediaType.APPLICATION_JSON));

        List<SupabaseDataClient.QuizQuestion> questions = new SupabaseRestClient(builder, properties, json).findQuizQuestions("t", QUIZ);

        assertThat(questions).hasSize(2);
        assertThat(questions.get(0).options()).extracting(SupabaseDataClient.Option::text).containsExactly("Paris", "Lyon");
        assertThat(questions.get(0).points()).isEqualTo(2);
        assertThat(questions.get(1).options()).extracting(SupabaseDataClient.Option::id).containsExactly("true");
        assertThat(questions.get(1).hint()).isNull();
        assertThat(questions.get(1).points()).isEqualTo(1);
    }

    @Test
    void storesQuizAttemptInTheTeamTable() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(REST + "/quiz_attempts"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer t"))
                .andExpect(jsonPath("$.status").value("completed"))
                .andExpect(jsonPath("$.answers[0].isCorrect").value(true))
                .andRespond(withStatus(HttpStatus.CREATED));

        new SupabaseRestClient(builder, properties, json).insertQuizAttempt("t", new SupabaseDataClient.QuizAttemptRow(
                QUIZ, UUID.randomUUID(), 1, 1, 100, List.of(Map.of("questionId", "x", "isCorrect", true)),
                Instant.now(), Instant.now(), 30));
        server.verify();
    }

    @Test
    void expiredTokenIsUnauthorized() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(REST + "/notebooks?select=id,title,subject_code&id=eq." + NOTEBOOK))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> new SupabaseRestClient(builder, properties, json).findCourse("t", NOTEBOOK))
                .isInstanceOf(ApiException.class).extracting("code").isEqualTo("unauthorized");
    }

    @Test
    void missingPublishableKeyIsAClearConfigurationError() {
        SupabaseProperties noKey = new SupabaseProperties("http://127.0.0.1:54321", null, "authenticated", null);

        assertThatThrownBy(() -> new SupabaseRestClient(RestClient.builder(), noKey, json).findCourse("t", NOTEBOOK))
                .isInstanceOf(ApiException.class).extracting("code").isEqualTo("configuration_missing");
    }
}
