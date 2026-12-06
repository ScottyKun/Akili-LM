package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.StudioQuizGenerationService;
import com.akili.api.services.dto.GenerateStudioQuizRequestDTO;
import com.akili.api.services.dto.GeneratedQuizDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Quiz du Studio générés par n8n, à la demande de l'élève (remplace l'appel direct à l'Edge Function generate-quiz). */
@RestController
@RequestMapping("/api/studio/quizzes")
@RequiredArgsConstructor
public class StudioQuizController {

    private final StudioQuizGenerationService service;

    @GetMapping("/availability")
    public Map<String, Boolean> availability() {
        return Map.of("available", service.available());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GeneratedQuizDTO generate(AuthenticatedUser user, @Valid @RequestBody GenerateStudioQuizRequestDTO request) {
        return service.generate(user, request);
    }
}
