package com.akili.api.services;

import com.akili.api.data.facades.SessionFacade;
import com.akili.api.data.jpa.AttemptStatus;
import com.akili.api.data.jpa.RevisionSession;
import com.akili.api.data.jpa.SessionAnswer;
import com.akili.api.data.jpa.SessionAttempt;
import com.akili.api.data.jpa.SessionQuestion;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.AnswerRequestDTO;
import com.akili.api.services.dto.AnswerResultDTO;
import com.akili.api.services.dto.AttemptDTO;
import com.akili.api.services.dto.AttemptResultDTO;
import com.akili.api.services.dto.CorrectionDTO;
import com.akili.api.services.dto.HintDTO;
import com.akili.api.services.dto.SessionSummaryDTO;
import com.akili.api.services.gamification.GameRule;
import com.akili.api.services.gamification.GameRules;
import com.akili.api.services.mappers.SessionMapper;
import com.akili.api.services.session.AnswerChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Déroulé d'une séance : correction immédiate de chaque réponse, {@code SESSION_MAX_TRIES} essais puis la réponse
 * est montrée ; « Passer » montre la réponse sans XP. La bonne réponse ne quitte le serveur qu'une fois la question verrouillée.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class SessionAttemptService {

    private final SessionFacade facade;
    private final SessionService sessionService;
    private final GamificationService gamificationService;
    private final GameRules gameRules;
    private final SessionMapper mapper;
    private final Clock clock;

    /** Démarre une tentative, ou reprend celle en cours sur cette séance. */
    public AttemptDTO start(UUID userId, UUID sessionId) {
        RevisionSession session = facade.getSession(userId, sessionId);
        SessionAttempt attempt = facade.inProgressAttempt(userId, sessionId).orElseGet(() -> {
            SessionAttempt created = new SessionAttempt();
            created.setSession(session);
            created.setUserId(userId);
            created.setStatus(AttemptStatus.IN_PROGRESS);
            created.setStartedAt(clock.instant());
            created.setQuestionCount(session.getQuestions().size());
            return facade.save(created);
        });
        return toResponse(attempt);
    }

    @Transactional(readOnly = true)
    public AttemptDTO get(UUID userId, UUID attemptId) {
        return toResponse(facade.getAttempt(userId, attemptId));
    }

    public AnswerResultDTO answer(UUID userId, UUID attemptId, AnswerRequestDTO request) {
        SessionAttempt attempt = openAttempt(userId, attemptId);
        SessionQuestion question = question(attempt, request.questionId());
        SessionAnswer answer = attempt.answerOrCreate(question);
        if (answer.isLocked()) {
            throw ApiException.conflict("question_locked", "Cette question est déjà terminée");
        }
        int maxTries = gameRules.get(GameRule.SESSION_MAX_TRIES);
        answer.setAnswer(request.answer().trim());
        answer.setAnsweredAt(clock.instant());
        answer.setTries(answer.getTries() + 1);
        boolean correct = AnswerChecker.isCorrect(question, answer.getAnswer());
        answer.setCorrect(correct);
        if (correct || answer.getTries() >= maxTries) {
            answer.setLocked(true);
            answer.setRevealed(!correct);
        }
        facade.save(attempt);
        return result(question, answer, maxTries);
    }

    /** « Passer » : la réponse est montrée, la question ne rapporte rien. */
    public AnswerResultDTO reveal(UUID userId, UUID attemptId, UUID questionId) {
        SessionAttempt attempt = openAttempt(userId, attemptId);
        SessionQuestion question = question(attempt, questionId);
        SessionAnswer answer = attempt.answerOrCreate(question);
        if (!answer.isLocked()) {
            answer.setLocked(true);
            answer.setRevealed(true);
            answer.setCorrect(false);
            answer.setAnsweredAt(clock.instant());
            facade.save(attempt);
        }
        return result(question, answer, gameRules.get(GameRule.SESSION_MAX_TRIES));
    }

    /** L'indice n'est envoyé qu'à la demande, ce qui permet d'en tenir compte dans les XP. */
    public HintDTO hint(UUID userId, UUID attemptId, UUID questionId) {
        SessionAttempt attempt = openAttempt(userId, attemptId);
        SessionQuestion question = question(attempt, questionId);
        if (question.getHint() == null) {
            throw ApiException.notFound("Pas d'indice pour cette question");
        }
        SessionAnswer answer = attempt.answerOrCreate(question);
        if (!answer.isLocked() && !answer.isHintUsed()) {
            answer.setHintUsed(true);
            facade.save(attempt);
        }
        return new HintDTO(question.getId(), question.getHint());
    }

    public AttemptResultDTO complete(UUID userId, UUID attemptId) {
        SessionAttempt attempt = facade.getAttemptForUpdate(userId, attemptId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw ApiException.conflict("attempt_closed", "Cette séance est déjà terminée");
        }
        int correctCount = 0;
        for (SessionQuestion question : attempt.getSession().getQuestions()) {
            SessionAnswer answer = attempt.answerOrCreate(question);
            if (!answer.isLocked()) {
                answer.setCorrect(answer.getAnswer() != null && AnswerChecker.isCorrect(question, answer.getAnswer()));
                answer.setLocked(true);
            }
            if (answer.isCorrect()) {
                correctCount++;
            }
        }
        int total = attempt.getSession().getQuestions().size();
        attempt.setCorrectCount(correctCount);
        attempt.setScorePercent(total == 0 ? 0 : Math.round(correctCount * 100f / total));

        GamificationService.Award award = gamificationService.awardForSession(attempt);

        Instant now = clock.instant();
        attempt.setStatus(AttemptStatus.COMPLETED);
        attempt.setCompletedAt(now);
        attempt.setXpAwarded(award.gain().total());
        facade.save(attempt);

        List<CorrectionDTO> corrections = attempt.getSession().getQuestions().stream()
                .map(q -> mapper.toCorrection(q, attempt.answerFor(q.getId()).orElse(null)))
                .toList();
        return new AttemptResultDTO(attempt.getId(), attempt.getSession().getId(), attempt.getSession().getTitle(),
                correctCount, total, attempt.getScorePercent(), Duration.between(attempt.getStartedAt(), now).toSeconds(),
                award.gain(), award.levelUp(), award.progress(), corrections);
    }

    public AttemptDTO abandon(UUID userId, UUID attemptId) {
        SessionAttempt attempt = openAttempt(userId, attemptId);
        attempt.setStatus(AttemptStatus.ABANDONED);
        attempt.setCompletedAt(clock.instant());
        attempt.setXpAwarded(0);
        return toResponse(facade.save(attempt));
    }

    private SessionAttempt openAttempt(UUID userId, UUID attemptId) {
        SessionAttempt attempt = facade.getAttempt(userId, attemptId);
        if (attempt.getStatus() != AttemptStatus.IN_PROGRESS) {
            throw ApiException.conflict("attempt_closed", "Cette séance est déjà terminée");
        }
        return attempt;
    }

    private static SessionQuestion question(SessionAttempt attempt, UUID questionId) {
        return attempt.getSession().getQuestions().stream()
                .filter(q -> q.getId().equals(questionId))
                .findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "question_not_found", "Question introuvable dans cette séance"));
    }

    private AnswerResultDTO result(SessionQuestion question, SessionAnswer answer, int maxTries) {
        boolean locked = answer.isLocked();
        return new AnswerResultDTO(question.getId(), answer.isCorrect(), answer.getTries(),
                locked ? 0 : Math.max(0, maxTries - answer.getTries()), locked, answer.isRevealed(),
                locked ? AnswerChecker.correctAnswerLabel(question) : null,
                locked ? question.getExplanation() : null);
    }

    private AttemptDTO toResponse(SessionAttempt attempt) {
        SessionSummaryDTO summary = sessionService.summaries(attempt.getUserId(), List.of(attempt.getSession())).getFirst();
        return mapper.toResponse(attempt, summary, gameRules.get(GameRule.SESSION_MAX_TRIES));
    }
}
