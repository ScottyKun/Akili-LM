package com.akili.api.services.gamification;

import com.akili.api.data.facades.GamificationFacade;
import com.akili.api.data.jpa.GameRuleSetting;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/** Lecture des règles du jeu en base, avec repli sur les valeurs par défaut. */
@Component
@RequiredArgsConstructor
public class GameRules {

    private final GamificationFacade facade;

    public Snapshot snapshot() {
        Map<GameRule, Integer> values = new EnumMap<>(GameRule.class);
        for (GameRuleSetting setting : facade.rules()) {
            try {
                GameRule rule = GameRule.valueOf(setting.getKey());
                if (rule.accepts(setting.getValue())) {
                    values.put(rule, setting.getValue());
                }
            } catch (IllegalArgumentException ignored) {
                // règle inconnue de cette version du code : ignorée
            }
        }
        return new Snapshot(values);
    }

    public int get(GameRule rule) {
        return snapshot().get(rule);
    }

    /** Valeurs figées pour la durée d'un calcul. */
    public record Snapshot(Map<GameRule, Integer> values) {

        public static Snapshot defaults() {
            return new Snapshot(Map.of());
        }

        public int get(GameRule rule) {
            return values.getOrDefault(rule, rule.defaultValue());
        }
    }
}
