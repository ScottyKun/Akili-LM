package com.akili.api.services.gamification;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StreakCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);

    @Test
    void noActivity() {
        StreakCalculator.Streak streak = StreakCalculator.compute(List.of(), TODAY);

        assertThat(streak.current()).isZero();
        assertThat(streak.best()).isZero();
        assertThat(streak.lastActivityDate()).isNull();
    }

    @Test
    void streakIncludingToday() {
        StreakCalculator.Streak streak = StreakCalculator.compute(
                List.of(TODAY, TODAY.minusDays(1), TODAY.minusDays(2), TODAY.minusDays(5)), TODAY);

        assertThat(streak.current()).isEqualTo(3);
        assertThat(streak.activeToday()).isTrue();
        assertThat(streak.best()).isEqualTo(3);
    }

    @Test
    void streakIsKeptUntilTheEndOfTodayWhenLastActivityWasYesterday() {
        StreakCalculator.Streak streak = StreakCalculator.compute(List.of(TODAY.minusDays(1), TODAY.minusDays(2)), TODAY);

        assertThat(streak.current()).isEqualTo(2);
        assertThat(streak.activeToday()).isFalse();
    }

    @Test
    void streakIsBrokenAfterAMissedDayButBestIsRemembered() {
        List<LocalDate> days = List.of(TODAY.minusDays(2), TODAY.minusDays(10), TODAY.minusDays(11), TODAY.minusDays(12),
                TODAY.minusDays(12));
        StreakCalculator.Streak streak = StreakCalculator.compute(days, TODAY);

        assertThat(streak.current()).isZero();
        assertThat(streak.best()).isEqualTo(3);
        assertThat(streak.lastActivityDate()).isEqualTo(TODAY.minusDays(2));
    }
}
