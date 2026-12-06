package com.akili.api.integration;

import com.akili.api.services.session.generation.GeneratedSession;
import com.akili.api.services.supabase.SupabaseDataClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SessionFlowIntegrationTest extends IntegrationTestSupport {

    private static final UUID NOTEBOOK = UUID.fromString("33333333-3333-3333-3333-333333333333");

    private final JsonMapper json = JsonMapper.builder().build();
    private final UUID studentId = UUID.randomUUID();
    private RequestPostProcessor student;

    @BeforeEach
    void course() {
        student = student(studentId);
        when(generator.available()).thenReturn(true);
        when(generator.name()).thenReturn("test");
        when(supabase.findCourse(anyString(), eq(NOTEBOOK)))
                .thenReturn(Optional.of(new SupabaseDataClient.Course(NOTEBOOK, "Fonctions du second degré", "mathematiques")));
        when(supabase.findSources(anyString(), eq(NOTEBOOK)))
                .thenReturn(List.of(new SupabaseDataClient.CourseSource("Chapitre 3", "Une fonction du second degré...")));
        when(generator.generate(any())).thenReturn(new GeneratedSession("Fonctions", List.of(
                new GeneratedSession.Question("SHORT_ANSWER", "Forme canonique de x^2-4x+3 ?", null, null,
                        List.of("(x-2)^2-1"), "Complète le carré", "On écrit x^2-4x = (x-2)^2-4."),
                new GeneratedSession.Question("TRUE_FALSE", "Si Δ < 0, le trinôme a deux racines.", null, "false", null, null, "Aucune."),
                new GeneratedSession.Question("MULTIPLE_CHOICE", "Sommet de (x-2)^2-1 ?", List.of(
                        new GeneratedSession.Option("a", "(2 ; -1)"), new GeneratedSession.Option("b", "(-2 ; 1)")), "a", null, null, null))));
    }

    private JsonNode body(ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    private JsonNode generate() throws Exception {
        return body(mvc.perform(post("/api/sessions").with(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notebookId\": \"" + NOTEBOOK + "\", \"questionCount\": 3}"))
                .andExpect(status().isCreated()));
    }

    private ResultActions answer(String attemptId, String questionId, String answer) throws Exception {
        return mvc.perform(post("/api/session-attempts/" + attemptId + "/answers").with(student).contentType(MediaType.APPLICATION_JSON)
                .content("{\"questionId\": \"" + questionId + "\", \"answer\": \"" + answer + "\"}"));
    }

    @Test
    void fullRevisionSessionAwardsXpAndUpdatesProgress() throws Exception {
        JsonNode session = generate();
        String sessionId = session.get("id").asString();
        assertThat(session.get("subject").get("code").asString()).isEqualTo("mathematiques");

        JsonNode attempt = body(mvc.perform(post("/api/sessions/" + sessionId + "/attempts").with(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions", hasSize(3)))
                .andExpect(jsonPath("$.questions[0].hasHint").value(true))
                .andExpect(jsonPath("$.questions[0].state").value(nullValue()))
                .andExpect(jsonPath("$.maxTries").value(3)));
        String attemptId = attempt.get("id").asString();
        String q1 = attempt.get("questions").get(0).get("id").asString();
        String q2 = attempt.get("questions").get(1).get("id").asString();
        String q3 = attempt.get("questions").get(2).get("id").asString();
        // ni réponse acceptée, ni indice, ni explication ne partent avant d'avoir répondu
        assertThat(attempt.toString()).doesNotContain("acceptedAnswers", "correctOption", "Complète le carré", "On écrit");

        answer(attemptId, q1, "(x-2)^2+1")
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.remainingTries").value(2))
                .andExpect(jsonPath("$.correctAnswer").value(nullValue()));
        answer(attemptId, q1, "(x − 2)² − 1")
                .andExpect(jsonPath("$.correct").value(true))
                .andExpect(jsonPath("$.locked").value(true))
                .andExpect(jsonPath("$.explanation").value("On écrit x^2-4x = (x-2)^2-4."));
        answer(attemptId, q2, "faux").andExpect(jsonPath("$.correct").value(true));
        mvc.perform(post("/api/session-attempts/" + attemptId + "/questions/" + q3 + "/reveal").with(student))
                .andExpect(jsonPath("$.revealed").value(true))
                .andExpect(jsonPath("$.correctAnswer").value("(2 ; -1)"));

        // 5 (2e essai) + 10 + 20 (terminée) + 15 (première activité du jour) = 50
        mvc.perform(post("/api/session-attempts/" + attemptId + "/complete").with(student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(2))
                .andExpect(jsonPath("$.scorePercent").value(67))
                .andExpect(jsonPath("$.xp.total").value(50))
                .andExpect(jsonPath("$.xp.breakdown", hasSize(3)))
                .andExpect(jsonPath("$.corrections", hasSize(3)))
                .andExpect(jsonPath("$.progress.totalXp").value(50));

        mvc.perform(post("/api/session-attempts/" + attemptId + "/complete").with(student))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("attempt_closed"));

        mvc.perform(get("/api/progress/me").with(student))
                .andExpect(jsonPath("$.summary.totalXp").value(50))
                .andExpect(jsonPath("$.streak.current").value(1))
                .andExpect(jsonPath("$.subjects[0].subject.code").value("mathematiques"))
                .andExpect(jsonPath("$.attemptsCompleted").value(1));

        mvc.perform(get("/api/sessions").param("notebookId", NOTEBOOK.toString()).with(student))
                .andExpect(jsonPath("$[0].attemptsCompleted").value(1))
                .andExpect(jsonPath("$[0].bestScorePercent").value(67));
    }

    @Test
    void replaysAreReducedThenCappedForTheDay() throws Exception {
        String sessionId = generate().get("id").asString();
        int[] expected = {20 + 15, 10, 10, 0}; // 1re fois (+ bonus du jour), 50 %, 50 %, plafond de 3 par jour atteint
        for (int round = 0; round < expected.length; round++) {
            String attemptId = body(mvc.perform(post("/api/sessions/" + sessionId + "/attempts").with(student))).get("id").asString();
            JsonNode result = body(mvc.perform(post("/api/session-attempts/" + attemptId + "/complete").with(student)));
            assertThat(result.get("xp").get("total").asInt()).as("tour %d", round + 1).isEqualTo(expected[round]);
            if (round == expected.length - 1) {
                assertThat(result.get("xp").get("message").asString()).contains("plus d'XP");
            }
        }
    }

    @Test
    void hintCostsXp() throws Exception {
        String sessionId = generate().get("id").asString();
        JsonNode attempt = body(mvc.perform(post("/api/sessions/" + sessionId + "/attempts").with(student)));
        String attemptId = attempt.get("id").asString();
        String q1 = attempt.get("questions").get(0).get("id").asString();

        mvc.perform(post("/api/session-attempts/" + attemptId + "/questions/" + q1 + "/hint").with(student))
                .andExpect(jsonPath("$.hint").value("Complète le carré"));
        answer(attemptId, q1, "(x-2)^2-1");

        // 10 - 3 (indice) + 20 + 15
        mvc.perform(post("/api/session-attempts/" + attemptId + "/complete").with(student))
                .andExpect(jsonPath("$.xp.total").value(42));
    }

    @Test
    void sessionsArePrivate() throws Exception {
        String sessionId = generate().get("id").asString();
        RequestPostProcessor someoneElse = student(UUID.randomUUID());

        mvc.perform(get("/api/sessions/" + sessionId).with(someoneElse)).andExpect(status().isNotFound());
        mvc.perform(post("/api/sessions/" + sessionId + "/attempts").with(someoneElse)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/sessions/" + sessionId).with(student)).andExpect(status().isNoContent());
        mvc.perform(get("/api/sessions/" + sessionId).with(student)).andExpect(status().isNotFound());
    }

    @Test
    void emptyOrUnknownCourseIsExplained() throws Exception {
        when(supabase.findSources(anyString(), eq(NOTEBOOK))).thenReturn(List.of());
        mvc.perform(post("/api/sessions").with(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notebookId\": \"" + NOTEBOOK + "\"}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("course_empty"));

        mvc.perform(post("/api/sessions").with(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notebookId\": \"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("course_not_found"));
    }

    @Test
    void dailyGenerationLimitIsConfigurable() throws Exception {
        mvc.perform(put("/api/admin/gamification/rules/DAILY_GENERATION_LIMIT").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\": 1}"))
                .andExpect(jsonPath("$.value").value(1));
        try {
            generate();
            mvc.perform(post("/api/sessions").with(student).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"notebookId\": \"" + NOTEBOOK + "\"}"))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.code").value("generation_limit_reached"));
        } finally {
            mvc.perform(put("/api/admin/gamification/rules/DAILY_GENERATION_LIMIT").with(admin())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"value\": 30}"));
        }
    }

    @Test
    void adminRulesAndLevelsAreValidated() throws Exception {
        mvc.perform(put("/api/admin/gamification/rules/REPLAY_PERCENT").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"value\": 150}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/admin/gamification/levels").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"levels\": [{\"level\": 1, \"title\": \"A\", \"xpThreshold\": 10}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_levels"));
        mvc.perform(get("/api/admin/gamification/levels").with(admin())).andExpect(jsonPath("$", hasSize(10)));
    }

    @Test
    void adminCanAdjustXp() throws Exception {
        mvc.perform(post("/api/admin/gamification/xp-adjustments").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\": \"" + studentId + "\", \"amount\": 120, \"note\": \"Compensation bug du 20/11\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/progress/me").with(student))
                .andExpect(jsonPath("$.summary.totalXp").value(120))
                .andExpect(jsonPath("$.summary.level.level").value(2))
                .andExpect(jsonPath("$.recentActivity[0].label").value("Ajustement"));
    }

    @Test
    void disabledGeneratorIsReportedBeforeReadingTheCourse() throws Exception {
        when(generator.available()).thenReturn(false);
        when(generator.generate(any())).thenThrow(new com.akili.api.exception.ApiException(
                org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE, "generation_unavailable", "off"));
        mvc.perform(post("/api/sessions").with(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notebookId\": \"" + NOTEBOOK + "\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("generation_unavailable"));
    }
}
