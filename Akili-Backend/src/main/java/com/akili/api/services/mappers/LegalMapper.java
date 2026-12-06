package com.akili.api.services.mappers;

import com.akili.api.data.jpa.Consent;
import com.akili.api.data.jpa.LegalDocument;
import com.akili.api.services.dto.ConsentDTO;
import com.akili.api.services.dto.LegalDocumentDTO;
import com.akili.api.services.dto.LegalDocumentSummaryDTO;
import org.springframework.stereotype.Component;

@Component
public class LegalMapper {

    public LegalDocumentSummaryDTO toSummary(LegalDocument document) {
        return new LegalDocumentSummaryDTO(document.getId(), document.getType(), document.getVersion(),
                document.getTitle(), document.getPublishedAt());
    }

    public LegalDocumentDTO toResponse(LegalDocument document) {
        return new LegalDocumentDTO(document.getId(), document.getType(), document.getVersion(), document.getTitle(),
                document.getContent(), document.getPublishedAt());
    }

    public ConsentDTO toResponse(Consent consent) {
        return new ConsentDTO(toSummary(consent.getDocument()), consent.getMethod(), consent.getAcceptedAt());
    }
}
