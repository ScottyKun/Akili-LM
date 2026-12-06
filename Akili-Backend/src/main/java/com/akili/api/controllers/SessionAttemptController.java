package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.SessionAttemptService;
import com.akili.api.services.dto.AnswerRequestDTO;
import com.akili.api.services.dto.AnswerResultDTO;
import com.akili.api.services.dto.AttemptDTO;
import com.akili.api.services.dto.AttemptResultDTO;
import com.akili.api.services.dto.HintDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/session-attempts/{attemptId}")
@RequiredArgsConstructor
public class SessionAttemptController {

    private final SessionAttemptService service;

    @GetMapping
    public AttemptDTO get(AuthenticatedUser user, @PathVariable UUID attemptId) {
        return service.get(user.id(), attemptId);
    }

    @PostMapping("/answers")
    public AnswerResultDTO answer(AuthenticatedUser user, @PathVariable UUID attemptId,
                                  @RequestBody @Valid AnswerRequestDTO request) {
        return service.answer(user.id(), attemptId, request);
    }

    @PostMapping("/questions/{questionId}/hint")
    public HintDTO hint(AuthenticatedUser user, @PathVariable UUID attemptId, @PathVariable UUID questionId) {
        return service.hint(user.id(), attemptId, questionId);
    }

    @PostMapping("/questions/{questionId}/reveal")
    public AnswerResultDTO reveal(AuthenticatedUser user, @PathVariable UUID attemptId, @PathVariable UUID questionId) {
        return service.reveal(user.id(), attemptId, questionId);
    }

    @PostMapping("/complete")
    public AttemptResultDTO complete(AuthenticatedUser user, @PathVariable UUID attemptId) {
        return service.complete(user.id(), attemptId);
    }

    @PostMapping("/abandon")
    public AttemptDTO abandon(AuthenticatedUser user, @PathVariable UUID attemptId) {
        return service.abandon(user.id(), attemptId);
    }
}
