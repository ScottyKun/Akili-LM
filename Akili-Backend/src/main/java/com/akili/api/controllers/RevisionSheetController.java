package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.RevisionSheetService;
import com.akili.api.services.dto.GenerateRevisionSheetRequestDTO;
import com.akili.api.services.dto.RevisionSheetDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

/** Fiches de révision d'un cours (carte mentale), générées par n8n à la demande de l'élève. */
@RestController
@RequestMapping("/api/studio/sheets")
@RequiredArgsConstructor
public class RevisionSheetController {

    private final RevisionSheetService service;

    @GetMapping("/availability")
    public Map<String, Boolean> availability() {
        return Map.of("available", service.available());
    }

    /** Dernière fiche du cours ; 204 si l'élève n'en a pas encore. */
    @GetMapping
    public ResponseEntity<RevisionSheetDTO> latest(AuthenticatedUser user, @RequestParam UUID notebookId) {
        return service.latest(user, notebookId).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RevisionSheetDTO generate(AuthenticatedUser user, @Valid @RequestBody GenerateRevisionSheetRequestDTO request) {
        return service.generate(user, request.notebookId());
    }
}
