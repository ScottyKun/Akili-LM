package com.akili.api.services.mappers;

import com.akili.api.data.jpa.Level;
import com.akili.api.data.jpa.XpEvent;
import com.akili.api.data.jpa.XpReason;
import com.akili.api.services.dto.LevelDTO;
import com.akili.api.services.dto.ProgressSummaryDTO;
import com.akili.api.services.dto.XpActivityDTO;
import com.akili.api.services.dto.XpLineDTO;
import com.akili.api.services.gamification.LevelResolver;
import org.springframework.stereotype.Component;

@Component
public class GamificationMapper {

    public LevelDTO toResponse(Level level) {
        return level == null ? null : new LevelDTO(level.getLevel(), level.getTitle(), level.getXpThreshold());
    }

    public Level toEntity(LevelDTO dto) {
        Level level = new Level();
        level.setLevel(dto.level());
        level.setTitle(dto.title().trim());
        level.setXpThreshold(dto.xpThreshold());
        return level;
    }

    public ProgressSummaryDTO toSummary(long totalXp, LevelResolver.Position position) {
        return new ProgressSummaryDTO(totalXp, toResponse(position.current()), toResponse(position.next()),
                position.xpToNext(), position.progressPercent());
    }

    public XpLineDTO toLine(XpReason reason, int amount) {
        return new XpLineDTO(reason, label(reason), amount);
    }

    public XpActivityDTO toResponse(XpEvent event) {
        return new XpActivityDTO(event.getCreatedAt(), event.getAmount(), event.getReason(), label(event.getReason()),
                event.getSubjectCode(), event.getNote());
    }

    /** Libellés affichés à l'élève. */
    public String label(XpReason reason) {
        return switch (reason) {
            case QUESTIONS -> "Bonnes réponses";
            case ATTEMPT_COMPLETED -> "Séance terminée";
            case PERFECT_BONUS -> "Sans faute";
            case DAILY_STREAK_BONUS -> "Révision du jour";
            case ADMIN_ADJUSTMENT -> "Ajustement";
        };
    }
}
