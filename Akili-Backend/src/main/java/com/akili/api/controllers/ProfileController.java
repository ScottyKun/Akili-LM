package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.ProfileService;
import com.akili.api.services.dto.ProfileDTO;
import com.akili.api.services.dto.UpdateProfileRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles/me")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService service;

    /** Profil de l'élève, créé au premier appel à partir des infos d'inscription. */
    @GetMapping
    public ProfileDTO me(AuthenticatedUser user) {
        return service.me(user);
    }

    @PatchMapping
    public ProfileDTO update(AuthenticatedUser user, @RequestBody @Valid UpdateProfileRequestDTO request) {
        return service.update(user, request);
    }
}
