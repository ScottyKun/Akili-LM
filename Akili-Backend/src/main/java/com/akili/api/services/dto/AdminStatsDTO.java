package com.akili.api.services.dto;

import java.util.List;

/** Chiffres clés du tableau de bord d'administration. */
public record AdminStatsDTO(
        long students,
        long activeStudentsLast7Days,
        long sessionsCompletedLast7Days,
        long quizzesCompletedLast7Days,
        List<GradeCountDTO> studentsByGrade
) {

    public record GradeCountDTO(String gradeCode, String gradeLabel, long students) {
    }
}
