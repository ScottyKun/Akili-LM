package com.akili.api.services.dto;

import java.util.List;

public record ProgressDTO(
        ProgressSummaryDTO summary,
        StreakDTO streak,
        List<SubjectProgressDTO> subjects,
        List<DailyXpDTO> last7Days,
        List<XpActivityDTO> recentActivity,
        long attemptsCompleted,
        Integer averageScore
) {
}
