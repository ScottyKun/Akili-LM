package com.akili.api.services.supabase;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Accès aux tables Supabase ({@code public}) au nom de l'élève : l'implémentation passe par l'API REST
 * avec son JWT, la RLS de l'équipe s'applique donc telle quelle (il ne voit et n'écrit que ses données).
 */
public interface SupabaseDataClient {

    Optional<Course> findCourse(String accessToken, UUID notebookId);

    List<CourseSource> findSources(String accessToken, UUID notebookId);

    Optional<Quiz> findQuiz(String accessToken, UUID quizId);

    List<QuizQuestion> findQuizQuestions(String accessToken, UUID quizId);

    /** Enregistre la tentative dans public.quiz_attempts (historique utilisé par le Studio). */
    void insertQuizAttempt(String accessToken, QuizAttemptRow attempt);

    record Course(UUID id, String title, String subjectCode) {
    }

    record CourseSource(String title, String content) {
    }

    record Quiz(UUID id, String title, UUID notebookId) {
    }

    /** Question telle que stockée par le workflow : options [{id, text}], {@code correctAnswer} = id de la bonne option. */
    record QuizQuestion(UUID id, int number, String text, String type, List<Option> options, String correctAnswer,
                        String hint, String explanation, int points) {
    }

    record Option(String id, String text) {
    }

    record QuizAttemptRow(UUID quizId, UUID userId, int score, int totalPoints, double percentage,
                          List<Map<String, Object>> answers, Instant startedAt, Instant completedAt, int timeSpentSeconds) {
    }
}
