package com.akili.api.services.gamification;

import com.akili.api.data.jpa.XpReason;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class XpCalculatorTest {

    private static final GameRules.Snapshot RULES = GameRules.Snapshot.defaults();

    private static XpCalculator.AnswerOutcome firstTry() {
        return new XpCalculator.AnswerOutcome(true, 1, false, false);
    }

    private static int total(List<XpCalculator.Line> lines) {
        return lines.stream().mapToInt(XpCalculator.Line::amount).sum();
    }

    private static int amount(List<XpCalculator.Line> lines, XpReason reason) {
        return lines.stream().filter(l -> l.reason() == reason).mapToInt(XpCalculator.Line::amount).sum();
    }

    @Test
    void perfectSessionEarnsQuestionsCompletionAndPerfectBonus() {
        List<XpCalculator.Line> lines = XpCalculator.compute(List.of(firstTry(), firstTry(), firstTry()), false, false, RULES);

        assertThat(amount(lines, XpReason.QUESTIONS)).isEqualTo(30);
        assertThat(amount(lines, XpReason.ATTEMPT_COMPLETED)).isEqualTo(20);
        assertThat(amount(lines, XpReason.PERFECT_BONUS)).isEqualTo(30);
        assertThat(total(lines)).isEqualTo(80);
    }

    @Test
    void retryHintAndRevealAreWorthLess() {
        List<XpCalculator.Line> lines = XpCalculator.compute(List.of(
                firstTry(),                                              // 10
                new XpCalculator.AnswerOutcome(true, 2, false, false),   // 5
                new XpCalculator.AnswerOutcome(true, 1, true, false),    // 10 - 3
                new XpCalculator.AnswerOutcome(false, 3, false, true)    // 0
        ), false, false, RULES);

        assertThat(amount(lines, XpReason.QUESTIONS)).isEqualTo(22);
        assertThat(amount(lines, XpReason.PERFECT_BONUS)).isZero();
    }

    @Test
    void hintPenaltyNeverMakesAQuestionNegative() {
        GameRules.Snapshot harsh = new GameRules.Snapshot(Map.of(GameRule.HINT_PENALTY, 50));
        List<XpCalculator.Line> lines = XpCalculator.compute(
                List.of(new XpCalculator.AnswerOutcome(true, 1, true, false)), false, false, harsh);

        assertThat(amount(lines, XpReason.QUESTIONS)).isZero();
    }

    @Test
    void replayIsReducedButDailyBonusIsNot() {
        List<XpCalculator.Line> lines = XpCalculator.compute(List.of(firstTry(), firstTry()), true, true, RULES);

        assertThat(amount(lines, XpReason.QUESTIONS)).isEqualTo(10);          // 20 * 50 %
        assertThat(amount(lines, XpReason.ATTEMPT_COMPLETED)).isEqualTo(10);  // 20 * 50 %
        assertThat(amount(lines, XpReason.PERFECT_BONUS)).isEqualTo(15);      // 30 * 50 %
        assertThat(amount(lines, XpReason.DAILY_STREAK_BONUS)).isEqualTo(15);
    }

    @Test
    void allWrongStillEarnsCompletionOnly() {
        List<XpCalculator.Line> lines = XpCalculator.compute(
                List.of(new XpCalculator.AnswerOutcome(false, 1, false, false)), false, false, RULES);

        assertThat(lines).extracting(XpCalculator.Line::reason).containsExactly(XpReason.ATTEMPT_COMPLETED);
    }
}
