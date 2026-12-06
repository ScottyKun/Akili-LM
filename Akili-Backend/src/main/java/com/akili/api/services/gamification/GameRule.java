package com.akili.api.services.gamification;

/**
 * Règles du jeu modifiables par un admin (table {@code game_rules}). Les valeurs par défaut servent
 * de repli si une ligne manque, et les bornes protègent contre une saisie absurde.
 */
public enum GameRule {
    QUESTION_CORRECT(10, 0, 1000),
    QUESTION_CORRECT_RETRY(5, 0, 1000),
    HINT_PENALTY(3, 0, 1000),
    ATTEMPT_COMPLETED(20, 0, 1000),
    PERFECT_BONUS(30, 0, 1000),
    DAILY_STREAK_BONUS(15, 0, 1000),
    REPLAY_PERCENT(50, 0, 100),
    SESSION_MAX_TRIES(3, 1, 10),
    DAILY_GENERATION_LIMIT(30, 1, 1000),
    MAX_REWARDED_COMPLETIONS_PER_DAY(3, 1, 100);

    private final int defaultValue;
    private final int min;
    private final int max;

    GameRule(int defaultValue, int min, int max) {
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
    }

    public int defaultValue() {
        return defaultValue;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public boolean accepts(int value) {
        return value >= min && value <= max;
    }
}
