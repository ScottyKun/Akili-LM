package com.akili.api.services.dto;

import com.akili.api.data.jpa.ConsentMethod;

import java.time.Instant;

public record ConsentDTO(LegalDocumentSummaryDTO document, ConsentMethod method, Instant acceptedAt) {
}
