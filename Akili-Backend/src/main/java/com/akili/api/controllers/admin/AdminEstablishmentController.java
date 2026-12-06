package com.akili.api.controllers.admin;

import com.akili.api.services.AdminEstablishmentService;
import com.akili.api.services.dto.AttachStudentRequestDTO;
import com.akili.api.services.dto.EstablishmentDTO;
import com.akili.api.services.dto.EstablishmentDetailDTO;
import com.akili.api.services.dto.EstablishmentRequestDTO;
import com.akili.api.services.dto.FollowedStudentsRequestDTO;
import com.akili.api.services.dto.InviteStaffRequestDTO;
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

import java.util.List;
import java.util.UUID;

/** Établissements, personnels et rattachement des élèves (en attendant l'espace établissement). */
@RestController
@RequestMapping("/api/admin/establishments")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class AdminEstablishmentController {

    private final AdminEstablishmentService service;

    @GetMapping
    public List<EstablishmentDTO> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EstablishmentDTO create(@Valid @RequestBody EstablishmentRequestDTO request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public EstablishmentDetailDTO detail(@PathVariable UUID id) {
        return service.detail(id);
    }

    @PutMapping("/{id}")
    public EstablishmentDTO update(@PathVariable UUID id, @Valid @RequestBody EstablishmentRequestDTO request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @PostMapping("/{id}/staff")
    public EstablishmentDetailDTO invite(@PathVariable UUID id, @Valid @RequestBody InviteStaffRequestDTO request) {
        return service.invite(id, request);
    }

    @DeleteMapping("/{id}/staff/{staffId}")
    public EstablishmentDetailDTO removeStaff(@PathVariable UUID id, @PathVariable UUID staffId) {
        return service.removeStaff(id, staffId);
    }

    @PutMapping("/{id}/staff/{staffId}/students")
    public EstablishmentDetailDTO setFollowedStudents(@PathVariable UUID id, @PathVariable UUID staffId,
                                                      @Valid @RequestBody FollowedStudentsRequestDTO request) {
        return service.setFollowedStudents(id, staffId, request);
    }

    @PostMapping("/{id}/students")
    public EstablishmentDetailDTO attachStudent(@PathVariable UUID id, @Valid @RequestBody AttachStudentRequestDTO request) {
        return service.attachStudent(id, request);
    }

    @DeleteMapping("/{id}/students/{userId}")
    public EstablishmentDetailDTO detachStudent(@PathVariable UUID id, @PathVariable UUID userId) {
        return service.detachStudent(id, userId);
    }
}
