package com.akili.api.controllers.admin;

import com.akili.api.services.GamificationService;
import com.akili.api.services.dto.GameRuleDTO;
import com.akili.api.services.dto.LevelDTO;
import com.akili.api.services.dto.LevelsRequestDTO;
import com.akili.api.services.dto.UpdateGameRuleRequestDTO;
import com.akili.api.services.dto.XpActivityDTO;
import com.akili.api.services.dto.XpAdjustmentRequestDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Barème des XP, grille des niveaux et corrections manuelles. */
@RestController
@RequestMapping("/api/admin/gamification")
@PreAuthorize("hasRole('admin')")
@RequiredArgsConstructor
public class AdminGamificationController {

    private final GamificationService service;

    @GetMapping("/levels")
    public List<LevelDTO> levels() {
        return service.levels();
    }

    @PutMapping("/levels")
    public List<LevelDTO> replaceLevels(@RequestBody @Valid LevelsRequestDTO request) {
        return service.replaceLevels(request);
    }

    @GetMapping("/rules")
    public List<GameRuleDTO> rules() {
        return service.rules();
    }

    @PutMapping("/rules/{key}")
    public GameRuleDTO updateRule(@PathVariable String key, @RequestBody @Valid UpdateGameRuleRequestDTO request) {
        return service.updateRule(key, request.value());
    }

    @PostMapping("/xp-adjustments")
    @ResponseStatus(HttpStatus.CREATED)
    public XpActivityDTO adjust(@RequestBody @Valid XpAdjustmentRequestDTO request) {
        return service.adjust(request);
    }
}
