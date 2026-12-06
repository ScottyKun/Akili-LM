package com.akili.api.services.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Ligne du journal : état du paramétrage après une modification. */
public record AdaptationHistoryDTO(Instant changedAt, String changedBy, boolean enabled, List<String> profiles,
                                   Map<String, String> overrides) {
}
