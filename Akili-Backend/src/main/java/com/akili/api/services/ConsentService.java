package com.akili.api.services;

import com.akili.api.data.facades.LegalFacade;
import com.akili.api.data.jpa.Consent;
import com.akili.api.data.jpa.ConsentMethod;
import com.akili.api.data.jpa.LegalDocument;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.ConsentDTO;
import com.akili.api.services.dto.LegalDocumentDTO;
import com.akili.api.services.dto.LegalDocumentSummaryDTO;
import com.akili.api.services.dto.PublishLegalDocumentRequestDTO;
import com.akili.api.services.mappers.LegalMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Documents juridiques versionnés et preuve des accords (RGPD). Seule la version en vigueur d'un document
 * peut être acceptée ; publier une nouvelle version la rend « en attente » pour tout le monde.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ConsentService {

    /** Clé de {@code user_metadata} remplie par le formulaire d'inscription. */
    public static final String SIGNUP_METADATA_KEY = "consent_document_ids";

    private final LegalFacade facade;
    private final LegalMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<LegalDocumentSummaryDTO> currentDocuments() {
        return facade.currentDocuments().stream().map(mapper::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public LegalDocumentDTO document(UUID id) {
        return mapper.toResponse(facade.getDocument(id));
    }

    @Transactional(readOnly = true)
    public List<LegalDocumentSummaryDTO> pending(UUID userId) {
        Set<UUID> accepted = facade.acceptedDocumentIds(userId);
        return facade.currentDocuments().stream()
                .filter(d -> !accepted.contains(d.getId()))
                .map(mapper::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ConsentDTO> consents(UUID userId) {
        return facade.consents(userId).stream().map(mapper::toResponse).toList();
    }

    public List<ConsentDTO> accept(UUID userId, Collection<UUID> documentIds, ConsentMethod method) {
        Map<UUID, LegalDocument> current = facade.currentDocuments().stream()
                .collect(Collectors.toMap(LegalDocument::getId, Function.identity()));
        for (UUID id : documentIds) {
            if (!current.containsKey(id)) {
                throw ApiException.badRequest("document_not_current",
                        "Ce document n'est pas la version en vigueur, recharge la page");
            }
        }
        Set<UUID> alreadyAccepted = facade.acceptedDocumentIds(userId);
        Instant now = clock.instant();
        List<ConsentDTO> created = new ArrayList<>();
        for (UUID id : Set.copyOf(documentIds)) {
            if (alreadyAccepted.contains(id)) {
                continue;
            }
            Consent consent = new Consent();
            consent.setUserId(userId);
            consent.setDocument(current.get(id));
            consent.setMethod(method);
            consent.setAcceptedAt(now);
            created.add(mapper.toResponse(facade.save(consent)));
        }
        return created;
    }

    /**
     * À la création du profil : enregistre les accords donnés dans le formulaire d'inscription
     * (identifiants transmis dans {@code user_metadata}), s'ils correspondent encore aux versions en vigueur.
     * L'inscription se fait avant toute session (email à confirmer) : c'est le seul moyen de les conserver.
     */
    public void importSignupConsents(AuthenticatedUser user) {
        if (!(user.userMetadata().get(SIGNUP_METADATA_KEY) instanceof Collection<?> raw)) {
            return;
        }
        Set<UUID> current = facade.currentDocuments().stream().map(LegalDocument::getId).collect(Collectors.toSet());
        List<UUID> ids = raw.stream()
                .map(String::valueOf)
                .map(ConsentService::parseUuid)
                .filter(current::contains)
                .toList();
        if (!ids.isEmpty()) {
            accept(user.id(), ids, ConsentMethod.SIGNUP);
        }
    }

    @Transactional(readOnly = true)
    public List<LegalDocumentDTO> allDocuments() {
        return facade.allDocuments().stream().map(mapper::toResponse).toList();
    }

    public LegalDocumentDTO publish(PublishLegalDocumentRequestDTO request) {
        if (facade.versionExists(request.type(), request.version())) {
            throw ApiException.conflict("version_exists", "Cette version existe déjà pour ce document");
        }
        LegalDocument document = new LegalDocument();
        document.setType(request.type());
        document.setVersion(request.version());
        document.setTitle(request.title().trim());
        document.setContent(request.content());
        document.setPublishedAt(clock.instant());
        return mapper.toResponse(facade.save(document));
    }

    public void deleteConsents(UUID userId) {
        facade.deleteConsents(userId);
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
