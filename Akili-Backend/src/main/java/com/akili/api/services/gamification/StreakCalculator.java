package com.akili.api.services.gamification;

import java.time.LocalDate;
import java.util.List;
import java.util.NavigableSet;
import java.util.TreeSet;

/** Séries de jours d'activité (au moins une tentative terminée dans la journée). Calcul pur. */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    public record Streak(int current, int best, boolean activeToday, LocalDate lastActivityDate) {
    }

    /**
     * @param activityDays jours d'activité, dans n'importe quel ordre, doublons acceptés
     * @param today        date du jour dans le fuseau de l'élève
     */
    public static Streak compute(List<LocalDate> activityDays, LocalDate today) {
        NavigableSet<LocalDate> days = new TreeSet<>(activityDays);
        if (days.isEmpty()) {
            return new Streak(0, 0, false, null);
        }

        boolean activeToday = days.contains(today);
        LocalDate cursor = activeToday ? today : today.minusDays(1);
        int current = 0;
        while (days.contains(cursor)) {
            current++;
            cursor = cursor.minusDays(1);
        }

        int best = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            best = Math.max(best, run);
            previous = day;
        }
        return new Streak(current, best, activeToday, days.last());
    }
}
