package com.akili.api.services;

import com.akili.api.config.properties.SessionGenerationProperties;
import com.akili.api.data.facades.SessionFacade;
import com.akili.api.data.jpa.AttemptStatus;
import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.RevisionSession;
import com.akili.api.data.jpa.SessionAttempt;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.jpa.Subject;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.GenerateSessionRequestDTO;
import com.akili.api.services.dto.SessionSummaryDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.gamification.GameRule;
import com.akili.api.services.gamification.GameRules;
import com.akili.api.services.mappers.SessionMapper;
import com.akili.api.services.session.generation.GeneratedSession;
import com.akili.api.services.session.generation.GeneratedSessionSanitizer;
import com.akili.api.services.session.generation.SessionGenerationRequest;
import com.akili.api.services.session.generation.SessionGenerator;
import com.akili.api.services.session.generation.SessionPrompt;
import com.akili.api.services.supabase.SupabaseDataClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Séances de révision. La génération lit le cours au nom de l'élève, appelle le générateur configuré,
 * valide strictement le résultat puis l'enregistre. Aucune transaction n'est ouverte pendant l'appel au
 * modèle (de quelques secondes à quelques minutes sur un modèle local) : seul l'enregistrement final l'est.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final int DEFAULT_QUESTIONS = 5;

    private final SessionFacade facade;
    private final SessionMapper mapper;
    private final ProfileService profileService;
    private final CatalogService catalogService;
    private final GamificationService gamificationService;
    private final GameRules gameRules;
    private final SupabaseDataClient supabase;
    private final SessionGenerator generator;
    private final SessionGenerationProperties properties;

    public SessionSummaryDTO generate(AuthenticatedUser user, GenerateSessionRequestDTO request) {
        StudentProfile profile = profileService.requireStudent(user);
        if (!generator.available()) {
            generator.generate(null);
        }

        int limit = gameRules.get(GameRule.DAILY_GENERATION_LIMIT);
        if (facade.countGeneratedSince(user.id(), gamificationService.startOfToday()) >= limit) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "generation_limit_reached",
                    "Tu as atteint la limite de " + limit + " séances générées aujourd'hui. Reviens demain !");
        }

        SupabaseDataClient.Course course = supabase.findCourse(user.accessToken(), request.notebookId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "course_not_found", "Cours introuvable"));
        String content = assembleContent(supabase.findSources(user.accessToken(), request.notebookId()));
        if (content.isBlank()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_CONTENT, "course_empty",
                    "Ce cours ne contient encore aucun texte exploitable : ajoute une source (texte collé, ou PDF analysé) puis réessaie");
        }

        Optional<Subject> subject = catalogService.findSubject(course.subjectCode());
        String gradeLabel = catalogService.findGrade(profile.getGradeCode()).map(Grade::getCode).orElse(null);
        String subjectLabel = subject.map(Subject::getLabel).orElse(null);
        int count = request.questionCount() != null ? request.questionCount() : DEFAULT_QUESTIONS;

        SessionGenerationRequest generation = new SessionGenerationRequest(count, gradeLabel, subjectLabel, course.title(), content,
                SessionPrompt.system(), SessionPrompt.user(count, gradeLabel, subjectLabel, course.title(), content));
        long started = System.currentTimeMillis();
        GeneratedSessionSanitizer.Result result = generateValid(generation, count,
                "Révision — " + Optional.ofNullable(course.title()).orElse("mon cours"));

        RevisionSession session = new RevisionSession();
        session.setUserId(user.id());
        session.setNotebookId(course.id());
        session.setSubjectCode(subject.map(Subject::getCode).orElse(null));
        session.setTitle(result.title());
        session.setGenerator(generator.name());
        result.questions().forEach(session::addQuestion);
        RevisionSession saved = facade.save(session);
        log.info("Session {} generated for user {} ({} questions, {}, {} ms)", saved.getId(), user.id(),
                result.questions().size(), generator.name(), System.currentTimeMillis() - started);
        return summaries(user.id(), List.of(saved)).getFirst();
    }

    /**
     * Génère puis valide ; recommence si la sortie du modèle est inexploitable ({@code generation_invalid}).
     * Les erreurs de transport ({@code generation_failed}, délai dépassé) ne sont pas retentées : l'élève attendrait deux fois.
     */
    private GeneratedSessionSanitizer.Result generateValid(SessionGenerationRequest generation, int count, String fallbackTitle) {
        int attempts = Math.max(1, properties.maxAttempts());
        for (int attempt = 1; ; attempt++) {
            try {
                GeneratedSession raw = generator.generate(generation);
                return GeneratedSessionSanitizer.sanitize(raw, count, fallbackTitle);
            } catch (ApiException e) {
                if (!"generation_invalid".equals(e.getCode()) || attempt >= attempts) {
                    throw e;
                }
                log.info("Generated session unusable (attempt {}/{}), retrying", attempt, attempts);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<SessionSummaryDTO> list(UUID userId, UUID notebookId) {
        return summaries(userId, facade.sessions(userId, notebookId));
    }

    @Transactional(readOnly = true)
    public SessionSummaryDTO get(UUID userId, UUID sessionId) {
        return summaries(userId, List.of(facade.getSession(userId, sessionId))).getFirst();
    }

    @Transactional
    public void delete(UUID userId, UUID sessionId) {
        facade.delete(facade.getSession(userId, sessionId));
    }

    /** Séances (et tentatives) d'un cours supprimé ; les événements XP restent (attempt_id passe à null). */
    @Transactional
    public void deleteForCourse(UUID userId, UUID notebookId) {
        List<RevisionSession> sessions = facade.sessions(userId, notebookId);
        sessions.forEach(facade::delete);
        if (!sessions.isEmpty()) {
            log.info("{} sessions deleted with course {} for user {}", sessions.size(), notebookId, userId);
        }
    }

    /** Résumés avec statistiques de tentatives, calculés en une requête pour toute la liste. */
    @Transactional(readOnly = true)
    public List<SessionSummaryDTO> summaries(UUID userId, List<RevisionSession> sessions) {
        Map<String, SubjectDTO> subjects = profileService.subjectDtos();
        Collection<UUID> ids = sessions.stream().map(RevisionSession::getId).toList();
        Map<UUID, List<SessionAttempt>> completed = facade.attempts(ids, AttemptStatus.COMPLETED).stream()
                .collect(Collectors.groupingBy(a -> a.getSession().getId()));
        Map<UUID, UUID> inProgress = facade.attempts(ids, AttemptStatus.IN_PROGRESS).stream()
                .filter(a -> a.getUserId().equals(userId))
                .collect(Collectors.toMap(a -> a.getSession().getId(), SessionAttempt::getId, (a, b) -> a));
        return sessions.stream().map(session -> {
            List<SessionAttempt> done = completed.getOrDefault(session.getId(), List.of());
            Integer best = done.stream().map(SessionAttempt::getScorePercent).filter(Objects::nonNull)
                    .max(Comparator.naturalOrder()).orElse(null);
            return mapper.toSummary(session, subjects.get(session.getSubjectCode()), done.size(), best, inProgress.get(session.getId()));
        }).toList();
    }

    private String assembleContent(List<SupabaseDataClient.CourseSource> sources) {
        StringBuilder builder = new StringBuilder();
        int max = properties.maxContentChars();
        for (SupabaseDataClient.CourseSource source : sources) {
            String block = "## " + Optional.ofNullable(source.title()).orElse("Document") + "\n" + source.content().strip() + "\n\n";
            if (builder.length() + block.length() > max) {
                builder.append(block, 0, Math.max(0, max - builder.length()));
                break;
            }
            builder.append(block);
        }
        return builder.toString().strip();
    }
}
