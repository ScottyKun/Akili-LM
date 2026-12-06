package com.akili.api.services;

import com.akili.api.data.jpa.Subject;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.OptionDTO;
import com.akili.api.services.dto.QuizAnswerDTO;
import com.akili.api.services.dto.QuizCorrectionDTO;
import com.akili.api.services.dto.QuizResultDTO;
import com.akili.api.services.dto.QuizResultRequestDTO;
import com.akili.api.services.gamification.XpCalculator;
import com.akili.api.services.session.AnswerChecker;
import com.akili.api.services.supabase.SupabaseDataClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Quiz du Studio : générés par l'Edge Function generate-quiz + workflow n8n dans public.quizzes / quiz_questions.
 * Le navigateur envoie ses réponses ici ; le backend relit les questions au nom de l'élève (RLS), recorrige,
 * attribue les XP, puis enregistre la tentative dans public.quiz_attempts.
 *
 * <p>Limite assumée pour la bêta : les bonnes réponses sont lisibles par l'élève dans public.quiz_questions,
 * ces XP sont donc moins sûrs que ceux des séances. Le plafond quotidien par quiz limite l'abus.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuizResultService {

    private final SupabaseDataClient supabase;
    private final ProfileService profileService;
    private final CatalogService catalogService;
    private final GamificationService gamificationService;
    private final Clock clock;

    public QuizResultDTO submit(AuthenticatedUser user, QuizResultRequestDTO request) {
        profileService.requireStudent(user);
        SupabaseDataClient.Quiz quiz = supabase.findQuiz(user.accessToken(), request.quizId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "quiz_not_found", "Quiz introuvable"));
        List<SupabaseDataClient.QuizQuestion> questions = supabase.findQuizQuestions(user.accessToken(), quiz.id());
        if (questions.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "quiz_empty", "Ce quiz ne contient aucune question");
        }

        Map<UUID, String> answers = request.answers().stream()
                .collect(Collectors.toMap(QuizAnswerDTO::questionId, QuizAnswerDTO::optionId, (a, b) -> b));
        Set<UUID> hints = new HashSet<>(Optional.ofNullable(request.hintsUsed()).orElse(List.of()));

        List<XpCalculator.AnswerOutcome> outcomes = new ArrayList<>();
        List<QuizCorrectionDTO> corrections = new ArrayList<>();
        List<Map<String, Object>> storedAnswers = new ArrayList<>();
        int correctCount = 0;
        int score = 0;
        int totalPoints = 0;
        for (SupabaseDataClient.QuizQuestion question : questions) {
            String given = answers.get(question.id());
            boolean correct = isCorrect(question, given);
            boolean hintUsed = hints.contains(question.id());
            totalPoints += question.points();
            if (correct) {
                correctCount++;
                score += question.points();
            }
            outcomes.add(new XpCalculator.AnswerOutcome(correct, given == null ? 0 : 1, hintUsed, false));
            corrections.add(new QuizCorrectionDTO(question.id(), question.number(), question.text(),
                    question.options().stream().map(o -> new OptionDTO(o.id(), o.text())).toList(),
                    given, correct, correctOptionId(question), correctLabel(question), question.explanation(), hintUsed));
            Map<String, Object> stored = new LinkedHashMap<>();
            stored.put("questionId", question.id().toString());
            stored.put("selectedAnswer", given);
            stored.put("isCorrect", correct);
            stored.put("hintUsed", hintUsed);
            storedAnswers.add(stored);
        }

        String subjectCode = supabase.findCourse(user.accessToken(), quiz.notebookId())
                .map(SupabaseDataClient.Course::subjectCode)
                .flatMap(catalogService::findSubject)
                .map(Subject::getCode)
                .orElse(null);
        GamificationService.Award award = gamificationService.awardForQuiz(user.id(), quiz.id(), subjectCode, outcomes);

        int duration = Optional.ofNullable(request.durationSeconds()).orElse(0);
        Instant completedAt = clock.instant();
        int percent = Math.round(correctCount * 100f / questions.size());
        try {
            supabase.insertQuizAttempt(user.accessToken(), new SupabaseDataClient.QuizAttemptRow(quiz.id(), user.id(), score,
                    totalPoints, percent, storedAnswers, completedAt.minusSeconds(duration), completedAt, duration));
        } catch (ApiException e) {
            // L'historique du Studio est secondaire : les XP sont déjà enregistrés, on ne fait pas échouer l'élève.
            log.warn("Quiz attempt not stored in public.quiz_attempts for quiz {}: {}", quiz.id(), e.getMessage());
        }

        return new QuizResultDTO(quiz.id(), quiz.title(), correctCount, questions.size(), percent, duration,
                award.gain(), award.levelUp(), award.progress(), corrections);
    }

    /** Réponse = id de l'option ; on tolère aussi le texte de l'option et vrai/faux, selon ce que le workflow stocke. */
    static boolean isCorrect(SupabaseDataClient.QuizQuestion question, String given) {
        if (given == null || given.isBlank() || question.correctAnswer() == null || question.correctAnswer().isBlank()) {
            return false;
        }
        String expected = question.correctAnswer().trim();
        if (given.trim().equalsIgnoreCase(expected)) {
            return true;
        }
        Map<String, String> texts = question.options().stream()
                .collect(Collectors.toMap(SupabaseDataClient.Option::id, SupabaseDataClient.Option::text, (a, b) -> a));
        String givenText = texts.get(given.trim());
        if (givenText != null && AnswerChecker.normalize(givenText).equals(AnswerChecker.normalize(expected))) {
            return true;
        }
        Boolean givenBool = AnswerChecker.toBoolean(givenText != null ? givenText : given);
        return givenBool != null && givenBool.equals(AnswerChecker.toBoolean(expected));
    }

    private static String correctOptionId(SupabaseDataClient.QuizQuestion question) {
        return question.options().stream()
                .filter(o -> isCorrect(question, o.id()))
                .map(SupabaseDataClient.Option::id)
                .findFirst()
                .orElse(question.correctAnswer());
    }

    private static String correctLabel(SupabaseDataClient.QuizQuestion question) {
        Map<String, SupabaseDataClient.Option> byId = question.options().stream()
                .collect(Collectors.toMap(SupabaseDataClient.Option::id, Function.identity(), (a, b) -> a));
        String id = correctOptionId(question);
        return Objects.requireNonNullElse(Optional.ofNullable(byId.get(id)).map(SupabaseDataClient.Option::text).orElse(null),
                question.correctAnswer());
    }
}
