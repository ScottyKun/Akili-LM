package com.akili.api.services;

import com.akili.api.services.supabase.SupabaseDataClient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class QuizResultServiceTest {

    private static SupabaseDataClient.QuizQuestion question(String type, String correct, SupabaseDataClient.Option... options) {
        return new SupabaseDataClient.QuizQuestion(UUID.randomUUID(), 1, "Q", type, List.of(options), correct, null, null, 1);
    }

    @Test
    void correctAnswerIsTheOptionId() {
        var q = question("multiple_choice", "b", new SupabaseDataClient.Option("a", "Paris"), new SupabaseDataClient.Option("b", "Lyon"));

        assertThat(QuizResultService.isCorrect(q, "b")).isTrue();
        assertThat(QuizResultService.isCorrect(q, "a")).isFalse();
        assertThat(QuizResultService.isCorrect(q, null)).isFalse();
    }

    @Test
    void workflowStoringTheOptionTextIsTolerated() {
        var q = question("multiple_choice", "Lyon", new SupabaseDataClient.Option("a", "Paris"), new SupabaseDataClient.Option("b", "Lyon"));

        assertThat(QuizResultService.isCorrect(q, "b")).isTrue();
    }

    @Test
    void trueFalseAcceptsFrenchWords() {
        var q = question("true_false", "false", new SupabaseDataClient.Option("v", "Vrai"), new SupabaseDataClient.Option("f", "Faux"));

        assertThat(QuizResultService.isCorrect(q, "f")).isTrue();
        assertThat(QuizResultService.isCorrect(q, "v")).isFalse();
    }
}
