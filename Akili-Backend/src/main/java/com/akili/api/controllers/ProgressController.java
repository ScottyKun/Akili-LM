package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.GamificationService;
import com.akili.api.services.dto.ProgressDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ProgressController {

    private final GamificationService service;

    /** Niveau, XP, série de jours, XP par matière, activité récente. */
    @GetMapping("/api/progress/me")
    public ProgressDTO progress(AuthenticatedUser user) {
        return service.progress(user.id());
    }
}
