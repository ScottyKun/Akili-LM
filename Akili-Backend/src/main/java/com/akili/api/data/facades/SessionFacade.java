package com.akili.api.data.facades;

import com.akili.api.data.jpa.AttemptStatus;
import com.akili.api.data.jpa.RevisionSession;
import com.akili.api.data.jpa.SessionAttempt;
import com.akili.api.data.repository.RevisionSessionRepository;
import com.akili.api.data.repository.SessionAttemptRepository;
import com.akili.api.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Séances de révision et tentatives. Lectures filtrées par élève : la séance d'un autre élève est « introuvable ». */
@Component
@RequiredArgsConstructor
public class SessionFacade {

    private final RevisionSessionRepository sessionRepository;
    private final SessionAttemptRepository attemptRepository;

    public RevisionSession getSession(UUID userId, UUID sessionId) {
        return sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> ApiException.notFound("Séance introuvable"));
    }

    public List<RevisionSession> sessions(UUID userId, UUID notebookId) {
        return notebookId == null
                ? sessionRepository.findAllByUserIdOrderByCreatedAtDesc(userId)
                : sessionRepository.findAllByUserIdAndNotebookIdOrderByCreatedAtDesc(userId, notebookId);
    }

    public List<RevisionSession> sessionsWithQuestions(UUID userId) {
        return sessionRepository.findAllWithQuestionsByUserId(userId);
    }

    public long countGeneratedSince(UUID userId, Instant since) {
        return sessionRepository.countByUserIdAndCreatedAtAfter(userId, since);
    }

    public RevisionSession save(RevisionSession session) {
        return sessionRepository.save(session);
    }

    public void delete(RevisionSession session) {
        sessionRepository.delete(session);
    }

    public SessionAttempt getAttempt(UUID userId, UUID attemptId) {
        return attemptRepository.findByIdAndUserId(attemptId, userId)
                .orElseThrow(() -> ApiException.notFound("Tentative introuvable"));
    }

    public SessionAttempt getAttemptForUpdate(UUID userId, UUID attemptId) {
        return attemptRepository.findForUpdate(attemptId, userId)
                .orElseThrow(() -> ApiException.notFound("Tentative introuvable"));
    }

    public Optional<SessionAttempt> inProgressAttempt(UUID userId, UUID sessionId) {
        return attemptRepository.findFirstBySessionIdAndUserIdAndStatusOrderByStartedAtDesc(sessionId, userId, AttemptStatus.IN_PROGRESS);
    }

    public List<SessionAttempt> attempts(Collection<UUID> sessionIds, AttemptStatus status) {
        return sessionIds.isEmpty() ? List.of() : attemptRepository.findAllBySessionIdInAndStatus(sessionIds, status);
    }

    public List<SessionAttempt> attempts(UUID userId) {
        return attemptRepository.findAllByUserIdOrderByStartedAtDesc(userId);
    }

    public boolean hasOtherCompletedAttempt(SessionAttempt attempt) {
        return attemptRepository.existsBySessionIdAndUserIdAndStatusAndIdNot(
                attempt.getSession().getId(), attempt.getUserId(), AttemptStatus.COMPLETED, attempt.getId());
    }

    public long completedToday(SessionAttempt attempt, Instant startOfDay) {
        return attemptRepository.countBySessionIdAndUserIdAndStatusAndCompletedAtAfter(
                attempt.getSession().getId(), attempt.getUserId(), AttemptStatus.COMPLETED, startOfDay);
    }

    public long countCompleted(UUID userId) {
        return attemptRepository.countByUserIdAndStatus(userId, AttemptStatus.COMPLETED);
    }

    public List<LocalDate> activityDays(UUID userId, String zone) {
        return attemptRepository.findActivityDays(userId, zone);
    }

    public List<SessionAttemptRepository.SubjectAttemptStats> statsBySubject(UUID userId) {
        return attemptRepository.statsBySubject(userId);
    }

    public List<SessionAttemptRepository.UserCount> completedByUser() {
        return attemptRepository.completedByUser();
    }

    public long countCompletedSince(Instant since) {
        return attemptRepository.countCompletedSince(since);
    }

    public SessionAttempt save(SessionAttempt attempt) {
        return attemptRepository.save(attempt);
    }

    public void deleteAll(UUID userId) {
        attemptRepository.deleteAllByUserId(userId);
        sessionRepository.deleteAllByUserId(userId);
    }
}
