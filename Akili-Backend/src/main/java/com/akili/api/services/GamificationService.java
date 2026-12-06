package com.akili.api.services;

import com.akili.api.data.facades.GamificationFacade;
import com.akili.api.data.facades.SessionFacade;
import com.akili.api.data.jpa.GameRuleSetting;
import com.akili.api.data.jpa.Level;
import com.akili.api.data.jpa.SessionAttempt;
import com.akili.api.data.jpa.XpEvent;
import com.akili.api.data.jpa.XpReason;
import com.akili.api.data.repository.SessionAttemptRepository;
import com.akili.api.data.repository.XpEventRepository;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.DailyXpDTO;
import com.akili.api.services.dto.GameRuleDTO;
import com.akili.api.services.dto.LevelDTO;
import com.akili.api.services.dto.LevelUpDTO;
import com.akili.api.services.dto.LevelsRequestDTO;
import com.akili.api.services.dto.ProgressDTO;
import com.akili.api.services.dto.ProgressSummaryDTO;
import com.akili.api.services.dto.StreakDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.dto.SubjectProgressDTO;
import com.akili.api.services.dto.XpActivityDTO;
import com.akili.api.services.dto.XpAdjustmentRequestDTO;
import com.akili.api.services.dto.XpGainDTO;
import com.akili.api.services.dto.XpLineDTO;
import com.akili.api.services.gamification.GameRule;
import com.akili.api.services.gamification.GameRules;
import com.akili.api.services.gamification.LevelResolver;
import com.akili.api.services.gamification.StreakCalculator;
import com.akili.api.services.gamification.XpCalculator;
import com.akili.api.services.mappers.GamificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * XP, niveaux et séries. Les XP ne sont jamais « déclarés » par le client : ils sont calculés ici,
 * à partir des réponses corrigées côté serveur, et journalisés ligne par ligne.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class GamificationService {

    private final GamificationFacade facade;
    private final SessionFacade sessionFacade;
    private final GameRules gameRules;
    private final GamificationMapper mapper;
    private final ProfileService profileService;
    private final Clock clock;
    private final ZoneId zone;

    public record Award(XpGainDTO gain, LevelUpDTO levelUp, ProgressSummaryDTO progress) {
    }

    /**
     * XP d'une séance terminée. À appeler AVANT de passer la tentative en COMPLETED
     * (le bonus du jour regarde si une autre séance ou un autre quiz a déjà été terminé aujourd'hui).
     */
    public Award awardForSession(SessionAttempt attempt) {
        List<XpCalculator.AnswerOutcome> outcomes = attempt.getSession().getQuestions().stream()
                .map(q -> attempt.answerFor(q.getId())
                        .map(a -> new XpCalculator.AnswerOutcome(a.isCorrect(), a.getTries(), a.isHintUsed(), a.isRevealed()))
                        .orElse(new XpCalculator.AnswerOutcome(false, 0, false, false)))
                .toList();
        boolean replay = sessionFacade.hasOtherCompletedAttempt(attempt);
        boolean capped = sessionFacade.completedToday(attempt, startOfToday()) >= gameRules.get(GameRule.MAX_REWARDED_COMPLETIONS_PER_DAY);
        return award(attempt.getUserId(), attempt.getSession().getSubjectCode(), outcomes, replay, capped, attempt.getId(), null,
                "Tu as déjà fait cette séance plusieurs fois aujourd'hui : elle ne rapporte plus d'XP avant demain.");
    }

    /** XP d'un quiz du Studio (public.quizzes), recorrigé par le backend. */
    public Award awardForQuiz(UUID userId, UUID quizId, String subjectCode, List<XpCalculator.AnswerOutcome> outcomes) {
        boolean replay = facade.hasQuizXp(userId, quizId);
        boolean capped = facade.quizCompletionsSince(userId, quizId, startOfToday()) >= gameRules.get(GameRule.MAX_REWARDED_COMPLETIONS_PER_DAY);
        return award(userId, subjectCode, outcomes, replay, capped, null, quizId,
                "Tu as déjà fait ce quiz plusieurs fois aujourd'hui : il ne rapporte plus d'XP avant demain.");
    }

    private Award award(UUID userId, String subjectCode, List<XpCalculator.AnswerOutcome> outcomes, boolean replay, boolean capped,
                        UUID sessionAttemptId, UUID quizId, String cappedMessage) {
        GameRules.Snapshot rules = gameRules.snapshot();
        boolean firstOfDay = !sessionFacade.activityDays(userId, zone.getId()).contains(today());
        List<XpCalculator.Line> lines = capped ? List.of() : XpCalculator.compute(outcomes, replay, firstOfDay, rules);
        List<Level> levels = facade.levels();
        long before = facade.totalXp(userId);

        List<XpEvent> events = lines.stream().map(line -> {
            XpEvent event = new XpEvent();
            event.setUserId(userId);
            event.setAmount(line.amount());
            event.setReason(line.reason());
            event.setSubjectCode(subjectCode);
            event.setAttemptId(sessionAttemptId);
            event.setQuizId(quizId);
            event.setNote(replay && line.reason() != XpReason.DAILY_STREAK_BONUS ? "Déjà terminé une fois : XP réduits" : null);
            return event;
        }).toList();
        facade.saveAll(events);

        int total = lines.stream().mapToInt(XpCalculator.Line::amount).sum();
        long after = before + total;
        int levelBefore = LevelResolver.levelNumber(levels, before);
        LevelResolver.Position position = LevelResolver.resolve(levels, after);
        LevelUpDTO levelUp = position.current() != null && position.current().getLevel() > levelBefore
                ? new LevelUpDTO(levelBefore, position.current().getLevel(), position.current().getTitle())
                : null;
        List<XpLineDTO> breakdown = lines.stream().map(l -> mapper.toLine(l.reason(), l.amount())).toList();
        return new Award(new XpGainDTO(total, breakdown, capped ? cappedMessage : null), levelUp, mapper.toSummary(after, position));
    }

    @Transactional(readOnly = true)
    public ProgressSummaryDTO summary(UUID userId) {
        long total = facade.totalXp(userId);
        return mapper.toSummary(total, LevelResolver.resolve(facade.levels(), total));
    }

    @Transactional(readOnly = true)
    public ProgressDTO progress(UUID userId) {
        LocalDate today = today();
        StreakCalculator.Streak streak = StreakCalculator.compute(sessionFacade.activityDays(userId, zone.getId()), today);

        Map<String, SubjectDTO> subjects = profileService.subjectDtos();
        Map<String, Long> xpBySubject = new HashMap<>();
        for (XpEventRepository.SubjectXp row : facade.xpBySubject(userId)) {
            if (row.getSubjectCode() != null) {
                xpBySubject.put(row.getSubjectCode(), row.getXp());
            }
        }
        Map<String, SessionAttemptRepository.SubjectAttemptStats> stats = new HashMap<>();
        long completedTotal = 0;
        double scoreSum = 0;
        for (SessionAttemptRepository.SubjectAttemptStats row : sessionFacade.statsBySubject(userId)) {
            completedTotal += row.getCompleted();
            scoreSum += (row.getAverageScore() == null ? 0 : row.getAverageScore()) * row.getCompleted();
            if (row.getSubjectCode() != null) {
                stats.put(row.getSubjectCode(), row);
            }
        }
        Set<String> codes = new java.util.LinkedHashSet<>(xpBySubject.keySet());
        codes.addAll(stats.keySet());
        List<SubjectProgressDTO> bySubject = codes.stream()
                .filter(subjects::containsKey)
                .map(code -> {
                    SessionAttemptRepository.SubjectAttemptStats s = stats.get(code);
                    return new SubjectProgressDTO(subjects.get(code), xpBySubject.getOrDefault(code, 0L),
                            s == null ? 0 : s.getCompleted(),
                            s == null || s.getAverageScore() == null ? null : (int) Math.round(s.getAverageScore()));
                })
                .sorted(Comparator.comparingLong(SubjectProgressDTO::xp).reversed()
                        .thenComparing(p -> p.subject().sortOrder()))
                .toList();

        Map<LocalDate, Long> daily = new LinkedHashMap<>();
        for (int i = 6; i >= 0; i--) {
            daily.put(today.minusDays(i), 0L);
        }
        Instant since = today.minusDays(6).atStartOfDay(zone).toInstant();
        for (XpEvent event : facade.eventsSince(userId, since)) {
            daily.computeIfPresent(event.getCreatedAt().atZone(zone).toLocalDate(), (d, xp) -> xp + event.getAmount());
        }
        List<DailyXpDTO> last7Days = daily.entrySet().stream().map(e -> new DailyXpDTO(e.getKey(), e.getValue())).toList();
        List<XpActivityDTO> recent = facade.recentEvents(userId).stream().map(mapper::toResponse).toList();

        long quizCompletions = facade.countQuizCompletions(userId);
        return new ProgressDTO(summary(userId),
                new StreakDTO(streak.current(), streak.best(), streak.activeToday(), streak.lastActivityDate()),
                bySubject, last7Days, recent, completedTotal + quizCompletions,
                completedTotal == 0 ? null : (int) Math.round(scoreSum / completedTotal));
    }

    @Transactional(readOnly = true)
    public List<LevelDTO> levels() {
        return facade.levels().stream().map(mapper::toResponse).toList();
    }

    /** Remplace la grille : niveaux 1..n contigus, niveau 1 à 0 XP, seuils strictement croissants. */
    public List<LevelDTO> replaceLevels(LevelsRequestDTO request) {
        List<LevelDTO> sorted = request.levels().stream().sorted(Comparator.comparingInt(LevelDTO::level)).toList();
        for (int i = 0; i < sorted.size(); i++) {
            LevelDTO level = sorted.get(i);
            if (level.level() != i + 1) {
                throw ApiException.badRequest("invalid_levels", "Les niveaux doivent se suivre à partir de 1");
            }
            if (i == 0 && level.xpThreshold() != 0) {
                throw ApiException.badRequest("invalid_levels", "Le niveau 1 doit commencer à 0 XP");
            }
            if (i > 0 && level.xpThreshold() <= sorted.get(i - 1).xpThreshold()) {
                throw ApiException.badRequest("invalid_levels", "Chaque niveau doit demander plus d'XP que le précédent");
            }
        }
        facade.replaceLevels(sorted.stream().map(mapper::toEntity).toList());
        return levels();
    }

    @Transactional(readOnly = true)
    public List<GameRuleDTO> rules() {
        Map<String, GameRuleSetting> stored = facade.rules().stream()
                .collect(Collectors.toMap(GameRuleSetting::getKey, s -> s));
        GameRules.Snapshot snapshot = gameRules.snapshot();
        List<GameRuleDTO> result = new ArrayList<>();
        for (GameRule rule : GameRule.values()) {
            GameRuleSetting setting = stored.get(rule.name());
            result.add(new GameRuleDTO(rule.name(), snapshot.get(rule),
                    setting == null ? rule.name() : setting.getDescription(), rule.defaultValue(), rule.min(), rule.max()));
        }
        return result;
    }

    public GameRuleDTO updateRule(String key, int value) {
        GameRule rule;
        try {
            rule = GameRule.valueOf(key);
        } catch (IllegalArgumentException e) {
            throw ApiException.notFound("Règle inconnue : " + key);
        }
        if (!rule.accepts(value)) {
            throw ApiException.badRequest("invalid_value", "Valeur attendue entre " + rule.min() + " et " + rule.max());
        }
        GameRuleSetting setting = facade.rule(key).orElseGet(() -> {
            GameRuleSetting created = new GameRuleSetting();
            created.setKey(key);
            created.setDescription(key);
            return created;
        });
        setting.setValue(value);
        facade.save(setting);
        return rules().stream().filter(r -> r.key().equals(key)).findFirst().orElseThrow();
    }

    public XpActivityDTO adjust(XpAdjustmentRequestDTO request) {
        if (request.amount() == 0) {
            throw ApiException.badRequest("invalid_amount", "Le montant ne peut pas être nul");
        }
        XpEvent event = new XpEvent();
        event.setUserId(request.userId());
        event.setAmount(request.amount());
        event.setReason(XpReason.ADMIN_ADJUSTMENT);
        event.setNote(request.note().trim());
        return mapper.toResponse(facade.saveAll(List.of(event)).getFirst());
    }

    @Transactional(readOnly = true)
    public List<XpActivityDTO> allEvents(UUID userId) {
        return facade.allEvents(userId).stream().map(mapper::toResponse).toList();
    }

    public void deleteEvents(UUID userId) {
        facade.deleteEvents(userId);
    }

    /** Début de la journée en cours dans le fuseau métier. */
    public Instant startOfToday() {
        return today().atStartOfDay(zone).toInstant();
    }

    private LocalDate today() {
        return LocalDate.now(clock.withZone(zone));
    }
}
