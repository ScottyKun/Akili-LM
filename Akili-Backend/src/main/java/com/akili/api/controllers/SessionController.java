package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.SessionAttemptService;
import com.akili.api.services.SessionService;
import com.akili.api.services.dto.AttemptDTO;
import com.akili.api.services.dto.GenerateSessionRequestDTO;
import com.akili.api.services.dto.SessionSummaryDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Séances de révision générées par le backend. */
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;
    private final SessionAttemptService attemptService;

    @GetMapping
    public List<SessionSummaryDTO> list(AuthenticatedUser user, @RequestParam(required = false) UUID notebookId) {
        return sessionService.list(user.id(), notebookId);
    }

    /** Génère une séance à partir d'un cours (synchrone : de quelques secondes à quelques minutes selon le modèle). */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionSummaryDTO generate(AuthenticatedUser user, @RequestBody @Valid GenerateSessionRequestDTO request) {
        return sessionService.generate(user, request);
    }

    /**
     * Supprime toutes les séances d'un cours, appelé quand l'élève supprime ce cours (le cours lui-même vit dans
     * Supabase). Les XP déjà gagnés sont conservés.
     */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteForCourse(AuthenticatedUser user, @RequestParam UUID notebookId) {
        sessionService.deleteForCourse(user.id(), notebookId);
    }

    @GetMapping("/{sessionId}")
    public SessionSummaryDTO get(AuthenticatedUser user, @PathVariable UUID sessionId) {
        return sessionService.get(user.id(), sessionId);
    }

    @DeleteMapping("/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(AuthenticatedUser user, @PathVariable UUID sessionId) {
        sessionService.delete(user.id(), sessionId);
    }

    /** Démarre une tentative, ou renvoie celle déjà en cours (reprise). */
    @PostMapping("/{sessionId}/attempts")
    public AttemptDTO start(AuthenticatedUser user, @PathVariable UUID sessionId) {
        return attemptService.start(user.id(), sessionId);
    }
}
