package com.akili.api.integration;

import com.akili.api.services.supabase.SupabaseDataClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Quiz du Studio : questions lues dans public.quiz_questions (simulé), correction et XP par le backend. */
class StudioQuizIntegrationTest extends IntegrationTestSupport {

    private static final UUID NOTEBOOK = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID QUIZ = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID Q1 = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID Q2 = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final UUID studentId = UUID.randomUUID();
    private RequestPostProcessor student;

    @BeforeEach
    void quiz() {
        student = student(studentId);
        when(supabase.findQuiz(anyString(), eq(QUIZ))).thenReturn(Optional.of(new SupabaseDataClient.Quiz(QUIZ, "Quiz Fonctions", NOTEBOOK)));
        when(supabase.findCourse(anyString(), eq(NOTEBOOK)))
                .thenReturn(Optional.of(new SupabaseDataClient.Course(NOTEBOOK, "Fonctions", "mathematiques")));
        when(supabase.findQuizQuestions(anyString(), eq(QUIZ))).thenReturn(List.of(
                new SupabaseDataClient.QuizQuestion(Q1, 1, "Sommet de (x-2)^2-1 ?", "multiple_choice",
                        List.of(new SupabaseDataClient.Option("a", "(2 ; -1)"), new SupabaseDataClient.Option("b", "(-2 ; 1)")),
                        "a", "Lis la forme canonique", "On lit (α ; β).", 1),
                new SupabaseDataClient.QuizQuestion(Q2, 2, "Δ < 0 : deux racines ?", "true_false",
                        List.of(new SupabaseDataClient.Option("true", "Vrai"), new SupabaseDataClient.Option("false", "Faux")),
                        "false", null, null, 1)));
    }

    private String body(String q1Answer, String q2Answer, boolean hintOnQ1) {
        return "{\"quizId\": \"" + QUIZ + "\", \"durationSeconds\": 42, \"answers\": ["
                + "{\"questionId\": \"" + Q1 + "\", \"optionId\": \"" + q1Answer + "\"},"
                + "{\"questionId\": \"" + Q2 + "\", \"optionId\": \"" + q2Answer + "\"}],"
                + "\"hintsUsed\": [" + (hintOnQ1 ? "\"" + Q1 + "\"" : "") + "]}";
    }

    @Test
    void studioQuizIsRegradedByTheBackendWithXpAndStoredForTheStudio() throws Exception {
        mvc.perform(post("/api/quiz-results").with(student).contentType(MediaType.APPLICATION_JSON).content(body("a", "true", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correctCount").value(1))
                .andExpect(jsonPath("$.scorePercent").value(50))
                .andExpect(jsonPath("$.corrections", hasSize(2)))
                .andExpect(jsonPath("$.corrections[1].correct").value(false))
                .andExpect(jsonPath("$.corrections[1].correctOptionId").value("false"))
                .andExpect(jsonPath("$.corrections[1].correctAnswer").value("Faux"))
                // 10 (Q1) + 20 (terminé) + 15 (première activité du jour)
                .andExpect(jsonPath("$.xp.total").value(45));

        ArgumentCaptor<SupabaseDataClient.QuizAttemptRow> attempt = ArgumentCaptor.forClass(SupabaseDataClient.QuizAttemptRow.class);
        verify(supabase).insertQuizAttempt(anyString(), attempt.capture());
        assertThat(attempt.getValue().score()).isEqualTo(1);
        assertThat(attempt.getValue().timeSpentSeconds()).isEqualTo(42);

        mvc.perform(get("/api/progress/me").with(student))
                .andExpect(jsonPath("$.summary.totalXp").value(45))
                .andExpect(jsonPath("$.streak.activeToday").value(true))
                .andExpect(jsonPath("$.subjects[0].subject.code").value("mathematiques"))
                .andExpect(jsonPath("$.attemptsCompleted").value(1));
    }

    @Test
    void replayIsHalfAndHintCosts() throws Exception {
        mvc.perform(post("/api/quiz-results").with(student).contentType(MediaType.APPLICATION_JSON).content(body("a", "false", false)))
                .andExpect(jsonPath("$.xp.total").value(10 + 10 + 20 + 30 + 15));
        // refait avec indice : (10 - 3 + 10) * 50 % + 20 * 50 % ; pas de « sans faute » (indice), pas de 2e bonus du jour
        mvc.perform(post("/api/quiz-results").with(student).contentType(MediaType.APPLICATION_JSON).content(body("a", "false", true)))
                .andExpect(jsonPath("$.xp.total").value(8 + 10));
    }

    @Test
    void unknownQuizAndAdminAccountsAreRejected() throws Exception {
        mvc.perform(post("/api/quiz-results").with(student).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quizId\": \"" + UUID.randomUUID() + "\", \"answers\": []}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("quiz_not_found"));
        mvc.perform(post("/api/quiz-results").with(admin()).contentType(MediaType.APPLICATION_JSON).content(body("a", "false", false)))
                .andExpect(status().isForbidden());
    }
}
