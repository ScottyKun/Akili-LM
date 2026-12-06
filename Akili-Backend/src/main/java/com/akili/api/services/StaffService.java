package com.akili.api.services;

import com.akili.api.data.jpa.StaffMember;
import com.akili.api.data.jpa.StaffRole;
import com.akili.api.data.repository.StaffMemberRepository;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Rôles d'établissement du compte connecté. Ils sont stockés en base (staff_members) : une personne est invitée par
 * email, et son compte est relié à l'invitation la première fois qu'il appelle le backend. Un personnel n'a pas
 * d'espace élève.
 */
@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class StaffService {

    public static final String ROLE_STUDENT = "student";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_SPECIALIST_TEACHER = "specialist_teacher";
    public static final String ROLE_ESTABLISHMENT_MANAGER = "establishment_manager";

    private final StaffMemberRepository repository;

    /** Fonctions du compte dans les établissements ; relie les invitations en attente portant son email. */
    public List<StaffMember> memberships(AuthenticatedUser user) {
        if (user.email() != null && !user.anonymous()) {
            List<StaffMember> pending = repository.findPendingInvitations(user.email());
            for (StaffMember invitation : pending) {
                invitation.setUserId(user.id());
                log.info("Staff invitation {} linked to user {}", invitation.getId(), user.id());
            }
            if (!pending.isEmpty()) {
                repository.saveAllAndFlush(pending);
            }
        }
        return repository.findByUserId(user.id());
    }

    /** Lecture seule (utilisable dans une transaction en lecture) : compte relié ou invitation à son email. */
    @Transactional(readOnly = true)
    public boolean isStaff(AuthenticatedUser user) {
        return repository.isStaff(user.id(), user.email() == null ? "" : user.email());
    }

    /** Espaces accessibles : admin (JWT), rôles d'établissement (base), sinon élève. */
    public List<String> roles(AuthenticatedUser user) {
        List<String> roles = new ArrayList<>();
        if (user.admin()) {
            roles.add(ROLE_ADMIN);
        }
        for (StaffMember member : memberships(user)) {
            String role = member.getRole().name().toLowerCase(Locale.ROOT);
            if (!roles.contains(role)) {
                roles.add(role);
            }
        }
        if (roles.isEmpty()) {
            roles.add(ROLE_STUDENT);
        }
        return roles;
    }

    /** Fonctions d'enseignant spécialisé du compte ; refuse l'accès s'il n'en a aucune. */
    public List<StaffMember> requireSpecialistTeacher(AuthenticatedUser user) {
        List<StaffMember> teacher = memberships(user).stream()
                .filter(m -> m.getRole() == StaffRole.SPECIALIST_TEACHER && m.getEstablishment().isActive())
                .toList();
        if (teacher.isEmpty()) {
            throw ApiException.forbidden("Cet espace est réservé aux enseignants spécialisés");
        }
        return teacher;
    }
}
