package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.QuizResultService;
import com.akili.api.services.dto.QuizResultDTO;
import com.akili.api.services.dto.QuizResultRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Validation d'un quiz du Studio (public.quizzes) : correction, XP, historique. */
@RestController
@RequiredArgsConstructor
public class QuizResultController {

    private final QuizResultService service;

    @PostMapping("/api/quiz-results")
    public QuizResultDTO submit(AuthenticatedUser user, @RequestBody @Valid QuizResultRequestDTO request) {
        return service.submit(user, request);
    }
}
