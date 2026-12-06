package com.akili.api.services.dto;

import com.akili.api.data.jpa.XpReason;

import java.time.Instant;

public record XpActivityDTO(Instant at, int amount, XpReason reason, String label, String subjectCode, String note) {
}
