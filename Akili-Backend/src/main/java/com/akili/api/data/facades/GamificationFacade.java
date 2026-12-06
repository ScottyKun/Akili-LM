package com.akili.api.data.facades;

import com.akili.api.data.jpa.GameRuleSetting;
import com.akili.api.data.jpa.Level;
import com.akili.api.data.jpa.XpEvent;
import com.akili.api.data.repository.GameRuleSettingRepository;
import com.akili.api.data.repository.LevelRepository;
import com.akili.api.data.repository.XpEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class GamificationFacade {

    private final LevelRepository levelRepository;
    private final GameRuleSettingRepository ruleRepository;
    private final XpEventRepository xpEventRepository;

    public List<Level> levels() {
        return levelRepository.findAllByOrderByLevelAsc();
    }

    public void replaceLevels(List<Level> levels) {
        levelRepository.deleteAllInBatch();
        levelRepository.flush();
        levelRepository.saveAll(levels);
    }

    public List<GameRuleSetting> rules() {
        return ruleRepository.findAllByOrderByKeyAsc();
    }

    public Optional<GameRuleSetting> rule(String key) {
        return ruleRepository.findById(key);
    }

    public GameRuleSetting save(GameRuleSetting setting) {
        return ruleRepository.save(setting);
    }

    public long totalXp(UUID userId) {
        return xpEventRepository.totalXp(userId);
    }

    public List<XpEventRepository.SubjectXp> xpBySubject(UUID userId) {
        return xpEventRepository.xpBySubject(userId);
    }

    public List<XpEvent> recentEvents(UUID userId) {
        return xpEventRepository.findTop10ByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<XpEvent> eventsSince(UUID userId, Instant since) {
        return xpEventRepository.findAllByUserIdAndCreatedAtAfterOrderByCreatedAtAsc(userId, since);
    }

    public List<XpEvent> allEvents(UUID userId) {
        return xpEventRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<XpEvent> saveAll(List<XpEvent> events) {
        return xpEventRepository.saveAll(events);
    }

    public boolean hasQuizXp(UUID userId, UUID quizId) {
        return xpEventRepository.existsByUserIdAndQuizId(userId, quizId);
    }

    public long quizCompletionsSince(UUID userId, UUID quizId, Instant since) {
        return xpEventRepository.countByUserIdAndQuizIdAndReasonAndCreatedAtAfter(
                userId, quizId, com.akili.api.data.jpa.XpReason.ATTEMPT_COMPLETED, since);
    }

    public long countQuizCompletions(UUID userId) {
        return xpEventRepository.countQuizCompletions(userId);
    }

    public List<XpEventRepository.UserXp> xpByUser() {
        return xpEventRepository.xpByUser();
    }

    public long countActiveUsersSince(Instant since) {
        return xpEventRepository.countActiveUsersSince(since);
    }

    public long countQuizCompletionsSince(Instant since) {
        return xpEventRepository.countQuizCompletionsSince(since);
    }

    public void deleteEvents(UUID userId) {
        xpEventRepository.deleteAllByUserId(userId);
    }
}
