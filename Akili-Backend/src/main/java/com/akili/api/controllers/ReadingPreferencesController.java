package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.AdaptationService;
import com.akili.api.services.ProfileService;
import com.akili.api.services.dto.ReadingPreferencesDTO;
import com.akili.api.services.dto.UpdateReadingPreferencesRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Réglages de lecture de l'élève connecté (police, taille, interligne…), proposés à tous les élèves.
 * Le nom de la route ne mentionne volontairement pas d'adaptation : il est visible dans le navigateur.
 */
@RestController
@RequestMapping("/api/me/reading-preferences")
@RequiredArgsConstructor
public class ReadingPreferencesController {

    private final ProfileService profileService;
    private final AdaptationService adaptationService;

    @GetMapping
    public ReadingPreferencesDTO get(AuthenticatedUser user) {
        return adaptationService.readingPreferences(profileService.requireStudent(user).getUserId());
    }

    @PatchMapping
    public ReadingPreferencesDTO update(AuthenticatedUser user, @Valid @RequestBody UpdateReadingPreferencesRequestDTO request) {
        return adaptationService.updateReadingPreferences(profileService.requireStudent(user).getUserId(), request.values());
    }

    @DeleteMapping
    public ReadingPreferencesDTO reset(AuthenticatedUser user) {
        return adaptationService.resetReadingPreferences(profileService.requireStudent(user).getUserId());
    }
}
