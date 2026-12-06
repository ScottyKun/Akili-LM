package com.akili.api.services.gamification;

import com.akili.api.data.jpa.XpReason;

import java.util.ArrayList;
import java.util.List;

/**
 * Barème des XP d'une tentative terminée. Calcul pur, sans accès aux données : testable isolément.
 *
 * <ul>
 *   <li>par bonne réponse : {@code QUESTION_CORRECT} du premier coup, {@code QUESTION_CORRECT_RETRY} après un essai raté,
 *       moins {@code HINT_PENALTY} si l'indice a été consulté (jamais négatif) ; question passée = 0 ;</li>
 *   <li>{@code ATTEMPT_COMPLETED} pour avoir terminé, {@code PERFECT_BONUS} si tout est juste du premier coup sans indice ;</li>
 *   <li>séance ou quiz déjà terminé auparavant : ces montants sont réduits à {@code REPLAY_PERCENT} % (on peut s'entraîner, sans farmer), puis plus rien au-delà de {@code MAX_REWARDED_COMPLETIONS_PER_DAY} fois par jour ;</li>
 *   <li>{@code DAILY_STREAK_BONUS} pour la première tentative terminée de la journée (non réduit).</li>
 * </ul>
 */
public final class XpCalculator {

    private XpCalculator() {
    }

    public record AnswerOutcome(boolean correct, int tries, boolean hintUsed, boolean revealed) {
    }

    public record Line(XpReason reason, int amount) {
    }

    public static List<Line> compute(List<AnswerOutcome> answers, boolean replay, boolean firstOfDay, GameRules.Snapshot rules) {
        int questionsXp = 0;
        boolean perfect = !answers.isEmpty();
        for (AnswerOutcome answer : answers) {
            boolean firstTry = answer.correct() && answer.tries() <= 1 && !answer.revealed();
            if (answer.correct() && !answer.revealed()) {
                int points = firstTry ? rules.get(GameRule.QUESTION_CORRECT) : rules.get(GameRule.QUESTION_CORRECT_RETRY);
                if (answer.hintUsed()) {
                    points = Math.max(0, points - rules.get(GameRule.HINT_PENALTY));
                }
                questionsXp += points;
            }
            perfect &= firstTry && !answer.hintUsed();
        }

        int completion = rules.get(GameRule.ATTEMPT_COMPLETED);
        int perfectBonus = perfect ? rules.get(GameRule.PERFECT_BONUS) : 0;
        if (replay) {
            int percent = rules.get(GameRule.REPLAY_PERCENT);
            questionsXp = questionsXp * percent / 100;
            completion = completion * percent / 100;
            perfectBonus = perfectBonus * percent / 100;
        }

        List<Line> lines = new ArrayList<>();
        addIfPositive(lines, XpReason.QUESTIONS, questionsXp);
        addIfPositive(lines, XpReason.ATTEMPT_COMPLETED, completion);
        addIfPositive(lines, XpReason.PERFECT_BONUS, perfectBonus);
        if (firstOfDay) {
            addIfPositive(lines, XpReason.DAILY_STREAK_BONUS, rules.get(GameRule.DAILY_STREAK_BONUS));
        }
        return lines;
    }

    private static void addIfPositive(List<Line> lines, XpReason reason, int amount) {
        if (amount > 0) {
            lines.add(new Line(reason, amount));
        }
    }
}
