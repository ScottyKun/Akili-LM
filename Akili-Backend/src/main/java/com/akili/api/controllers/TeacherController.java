package com.akili.api.controllers;

import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.TeacherService;
import com.akili.api.services.dto.AdaptationCatalogDTO;
import com.akili.api.services.dto.AdaptationHistoryDTO;
import com.akili.api.services.dto.StudentAdaptationDTO;
import com.akili.api.services.dto.TeacherAccountDTO;
import com.akili.api.services.dto.TeacherStudentDTO;
import com.akili.api.services.dto.UpdateStudentAdaptationRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Espace enseignant spécialisé. Le rôle est vérifié en base par le service (staff_members), pas dans le JWT.
 */
@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService service;

    @GetMapping("/me")
    public TeacherAccountDTO me(AuthenticatedUser user) {
        return service.account(user);
    }

    @GetMapping("/students")
    public List<TeacherStudentDTO> students(AuthenticatedUser user) {
        return service.students(user);
    }

    /** Besoins et réglages proposés ; avec {@code studentId}, restreints à ce qu'autorise l'établissement de l'élève. */
    @GetMapping("/adaptation/catalog")
    public AdaptationCatalogDTO catalog(AuthenticatedUser user, @RequestParam(required = false) UUID studentId) {
        return service.catalog(user, studentId);
    }

    @GetMapping("/students/{studentId}/adaptation")
    public StudentAdaptationDTO adaptation(AuthenticatedUser user, @PathVariable UUID studentId) {
        return service.adaptation(user, studentId);
    }

    @PutMapping("/students/{studentId}/adaptation")
    public StudentAdaptationDTO update(AuthenticatedUser user, @PathVariable UUID studentId,
                                       @Valid @RequestBody UpdateStudentAdaptationRequestDTO request) {
        return service.update(user, studentId, request);
    }

    @GetMapping("/students/{studentId}/adaptation/history")
    public List<AdaptationHistoryDTO> history(AuthenticatedUser user, @PathVariable UUID studentId) {
        return service.history(user, studentId);
    }
}
