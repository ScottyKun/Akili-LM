package com.akili.api.controllers.admin;

import com.akili.api.services.ConsentService;
import com.akili.api.services.dto.LegalDocumentDTO;
import com.akili.api.services.dto.PublishLegalDocumentRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Documents juridiques : historique complet et publication d'une nouvelle version (qui redemande l'accord à tous). */
@RestController
@RequestMapping("/api/admin/legal/documents")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class AdminLegalController {

    private final ConsentService service;

    @GetMapping
    public List<LegalDocumentDTO> all() {
        return service.allDocuments();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LegalDocumentDTO publish(@RequestBody @Valid PublishLegalDocumentRequestDTO request) {
        return service.publish(request);
    }
}
