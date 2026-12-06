package com.akili.api.services;

import com.akili.api.data.facades.SessionFacade;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.AccountExportDTO;
import com.akili.api.services.mappers.SessionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Droits RGPD sur les données détenues par le backend : accès / portabilité (export JSON) et effacement.
 * Les cours (notebooks, documents), les quiz du Studio et le compte de connexion sont dans Supabase :
 * voir docs/rgpd-consentement.md.
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class AccountService {

    private final ProfileService profileService;
    private final ConsentService consentService;
    private final GamificationService gamificationService;
    private final SessionFacade sessionFacade;
    private final SessionMapper sessionMapper;
    private final Clock clock;
    private final AdaptationService adaptationService;

    public AccountExportDTO export(AuthenticatedUser user) {
        profileService.requireStudent(user);
        return new AccountExportDTO(
                clock.instant(),
                profileService.me(user),
                consentService.consents(user.id()),
                sessionFacade.sessionsWithQuestions(user.id()).stream().map(sessionMapper::toExport).toList(),
                sessionFacade.attempts(user.id()).stream().map(sessionMapper::toExport).toList(),
                gamificationService.allEvents(user.id()),
                adaptationService.export(user.id()));
    }

    /**
     * Efface tout ce que le backend détient sur l'élève. Le profil sera recréé vide à la prochaine connexion.
     * La suppression du profil emporte, par cascade, le paramétrage d'adaptation, son journal, les réglages de lecture,
     * le rattachement à l'établissement et le suivi par les enseignants.
     */
    public void deleteData(AuthenticatedUser user) {
        gamificationService.deleteEvents(user.id());
        sessionFacade.deleteAll(user.id());
        consentService.deleteConsents(user.id());
        profileService.delete(user.id());
        log.info("Backend data erased for user {}", user.id());
    }
}
