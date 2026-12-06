package com.akili.api.services.gamification;

import com.akili.api.data.jpa.Level;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Niveau atteint pour un total d'XP. Calcul pur sur la grille de niveaux (triée ou non). */
public final class LevelResolver {

    private LevelResolver() {
    }

    public record Position(Level current, Level next, Long xpToNext, int progressPercent) {
    }

    public static Position resolve(List<Level> levels, long totalXp) {
        List<Level> sorted = levels.stream().sorted(Comparator.comparingInt(Level::getXpThreshold)).toList();
        if (sorted.isEmpty()) {
            return new Position(null, null, null, 0);
        }
        Level current = sorted.getFirst();
        Level next = null;
        for (Level level : sorted) {
            if (level.getXpThreshold() <= totalXp) {
                current = level;
            } else {
                next = level;
                break;
            }
        }
        if (next == null) {
            return new Position(current, null, null, 100);
        }
        long span = next.getXpThreshold() - current.getXpThreshold();
        long done = totalXp - current.getXpThreshold();
        int percent = span <= 0 ? 0 : (int) Math.min(100, Math.max(0, done * 100 / span));
        return new Position(current, next, next.getXpThreshold() - totalXp, percent);
    }

    public static int levelNumber(List<Level> levels, long totalXp) {
        return Optional.ofNullable(resolve(levels, totalXp).current()).map(Level::getLevel).orElse(1);
    }
}
