package com.akili.api.controllers;

import com.akili.api.data.jpa.ConsentMethod;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.ConsentService;
import com.akili.api.services.dto.AcceptConsentsRequestDTO;
import com.akili.api.services.dto.ConsentDTO;
import com.akili.api.services.dto.LegalDocumentDTO;
import com.akili.api.services.dto.LegalDocumentSummaryDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class LegalController {

    private final ConsentService service;

    /** Versions en vigueur (public : liens du formulaire d'inscription). */
    @GetMapping("/api/legal/documents")
    public List<LegalDocumentSummaryDTO> currentDocuments() {
        return service.currentDocuments();
    }

    /** Texte d'un document (public). */
    @GetMapping("/api/legal/documents/{id}")
    public LegalDocumentDTO document(@PathVariable UUID id) {
        return service.document(id);
    }

    @GetMapping("/api/consents/me")
    public List<ConsentDTO> myConsents(AuthenticatedUser user) {
        return service.consents(user.id());
    }

    /** Accord donné dans l'application (nouvelle version d'un document, ancien compte sans accord tracé). */
    @PostMapping("/api/consents")
    public List<ConsentDTO> accept(AuthenticatedUser user, @RequestBody @Valid AcceptConsentsRequestDTO request) {
        return service.accept(user.id(), request.documentIds(), ConsentMethod.IN_APP);
    }
}
