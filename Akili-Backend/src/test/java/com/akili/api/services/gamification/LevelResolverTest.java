package com.akili.api.services.gamification;

import com.akili.api.data.jpa.Level;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LevelResolverTest {

    private static Level level(int number, int threshold) {
        Level level = new Level();
        level.setLevel(number);
        level.setTitle("L" + number);
        level.setXpThreshold(threshold);
        return level;
    }

    private final List<Level> levels = List.of(level(3, 250), level(1, 0), level(2, 100));

    @Test
    void resolvesCurrentAndNextLevel() {
        LevelResolver.Position position = LevelResolver.resolve(levels, 175);

        assertThat(position.current().getLevel()).isEqualTo(2);
        assertThat(position.next().getLevel()).isEqualTo(3);
        assertThat(position.xpToNext()).isEqualTo(75);
        assertThat(position.progressPercent()).isEqualTo(50);
    }

    @Test
    void exactThresholdReachesTheLevel() {
        assertThat(LevelResolver.levelNumber(levels, 100)).isEqualTo(2);
        assertThat(LevelResolver.levelNumber(levels, 99)).isEqualTo(1);
    }

    @Test
    void maxLevelHasNoNext() {
        LevelResolver.Position position = LevelResolver.resolve(levels, 10_000);

        assertThat(position.current().getLevel()).isEqualTo(3);
        assertThat(position.next()).isNull();
        assertThat(position.progressPercent()).isEqualTo(100);
    }
}
