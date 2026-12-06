package com.akili.api.controllers.admin;

import com.akili.api.services.CatalogService;
import com.akili.api.services.dto.CatalogDTO;
import com.akili.api.services.dto.CurriculumRequestDTO;
import com.akili.api.services.dto.GradeDTO;
import com.akili.api.services.dto.GradeRequestDTO;
import com.akili.api.services.dto.OrderRequestDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.dto.SubjectRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestion du catalogue : classes, matières et programme de chaque classe. */
@RestController
@RequestMapping("/api/admin/catalog")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class AdminCatalogController {

    private final CatalogService service;

    /** Catalogue complet, éléments désactivés compris. */
    @GetMapping
    public CatalogDTO catalog() {
        return service.fullCatalog();
    }

    @PostMapping("/grades")
    @ResponseStatus(HttpStatus.CREATED)
    public GradeDTO createGrade(@RequestBody @Valid GradeRequestDTO request) {
        return service.createGrade(request);
    }

    /** Nouvel ordre des classes (toutes, de la première à la dernière). */
    @PutMapping("/grades/order")
    public CatalogDTO reorderGrades(@RequestBody @Valid OrderRequestDTO request) {
        return service.reorderGrades(request.codes());
    }

    @PutMapping("/grades/{code}")
    public GradeDTO updateGrade(@PathVariable String code, @RequestBody @Valid GradeRequestDTO request) {
        return service.updateGrade(code, request);
    }

    @DeleteMapping("/grades/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGrade(@PathVariable String code) {
        service.deleteGrade(code);
    }

    /** Remplace le programme de la classe (ordre de la liste = ordre d'affichage). */
    @PutMapping("/grades/{code}/subjects")
    public GradeDTO replaceCurriculum(@PathVariable String code, @RequestBody @Valid CurriculumRequestDTO request) {
        return service.replaceCurriculum(code, request);
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectDTO createSubject(@RequestBody @Valid SubjectRequestDTO request) {
        return service.createSubject(request);
    }

    /** Nouvel ordre des matières (toutes, de la première à la dernière). */
    @PutMapping("/subjects/order")
    public CatalogDTO reorderSubjects(@RequestBody @Valid OrderRequestDTO request) {
        return service.reorderSubjects(request.codes());
    }

    @PutMapping("/subjects/{code}")
    public SubjectDTO updateSubject(@PathVariable String code, @RequestBody @Valid SubjectRequestDTO request) {
        return service.updateSubject(code, request);
    }

    @DeleteMapping("/subjects/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable String code) {
        service.deleteSubject(code);
    }
}
