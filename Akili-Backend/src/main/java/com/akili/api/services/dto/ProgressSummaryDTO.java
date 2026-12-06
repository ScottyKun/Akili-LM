package com.akili.api.services.dto;

/**
 * @param nextLevel       null au niveau maximum
 * @param progressPercent avancement vers le niveau suivant (100 au niveau maximum)
 */
public record ProgressSummaryDTO(long totalXp, LevelDTO level, LevelDTO nextLevel, Long xpToNextLevel, int progressPercent) {
}
