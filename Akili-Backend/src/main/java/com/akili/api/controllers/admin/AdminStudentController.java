package com.akili.api.controllers.admin;

import com.akili.api.services.AdminStudentService;
import com.akili.api.services.dto.AdminStatsDTO;
import com.akili.api.services.dto.AdminStudentDTO;
import com.akili.api.services.dto.AdminStudentDetailDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Élèves inscrits et chiffres clés (lecture seule). */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class AdminStudentController {

    private final AdminStudentService service;

    @GetMapping("/stats")
    public AdminStatsDTO stats() {
        return service.stats();
    }

    @GetMapping("/students")
    public List<AdminStudentDTO> students(@RequestParam(required = false) String search,
                                          @RequestParam(required = false) String grade) {
        return service.list(search, grade);
    }

    @GetMapping("/students/{userId}")
    public AdminStudentDetailDTO student(@PathVariable UUID userId) {
        return service.detail(userId);
    }
}
