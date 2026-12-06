package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.MeDTO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Identité vue par le backend, telle qu'extraite du JWT Supabase.
 * Sert à valider la chaîne frontend → backend (token transmis, signature vérifiée, CORS).
 * Le profil élève (prénom, classe, matières) arrivera sur {@code /api/profiles/me}.
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    @GetMapping
    public MeDTO me(AuthenticatedUser user) {
        return new MeDTO(user.id(), user.email(), user.role(), user.anonymous());
    }
}
