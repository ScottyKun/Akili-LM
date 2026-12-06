package com.akili.api.services.dto;

public record SubjectProgressDTO(SubjectDTO subject, long xp, long attemptsCompleted, Integer averageScore) {
}
