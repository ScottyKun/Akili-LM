package com.akili.api.data.facades;

import com.akili.api.data.jpa.Consent;
import com.akili.api.data.jpa.LegalDocument;
import com.akili.api.data.jpa.LegalDocumentType;
import com.akili.api.data.repository.ConsentRepository;
import com.akili.api.data.repository.LegalDocumentRepository;
import com.akili.api.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class LegalFacade {

    private final LegalDocumentRepository documentRepository;
    private final ConsentRepository consentRepository;

    /** Version en vigueur de chaque type de document (la plus récente publiée). */
    public List<LegalDocument> currentDocuments() {
        return Arrays.stream(LegalDocumentType.values())
                .map(documentRepository::findFirstByTypeOrderByPublishedAtDesc)
                .flatMap(Optional::stream)
                .toList();
    }

    public List<LegalDocument> allDocuments() {
        return documentRepository.findAllByOrderByTypeAscPublishedAtDesc();
    }

    public LegalDocument getDocument(UUID id) {
        return documentRepository.findById(id).orElseThrow(() -> ApiException.notFound("Document introuvable"));
    }

    public boolean versionExists(LegalDocumentType type, String version) {
        return documentRepository.existsByTypeAndVersion(type, version);
    }

    public LegalDocument save(LegalDocument document) {
        return documentRepository.save(document);
    }

    public Set<UUID> acceptedDocumentIds(UUID userId) {
        return consentRepository.findAcceptedDocumentIds(userId);
    }

    public List<Consent> consents(UUID userId) {
        return consentRepository.findAllByUserIdWithDocument(userId);
    }

    public Consent save(Consent consent) {
        return consentRepository.save(consent);
    }

    public void deleteConsents(UUID userId) {
        consentRepository.deleteAllByUserId(userId);
    }
}
