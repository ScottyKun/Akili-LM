package com.akili.api.services;

import com.akili.api.data.facades.ProfileFacade;
import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.jpa.Subject;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.LegalDocumentSummaryDTO;
import com.akili.api.services.dto.ProfileDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.dto.UpdateProfileRequestDTO;
import com.akili.api.services.mappers.CatalogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Profil élève. Créé automatiquement au premier appel à partir de ce que l'élève a saisi à l'inscription
 * (prénom, classe, accords) : aucun compte existant n'a d'étape supplémentaire à faire.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ProfileService {

    private final ProfileFacade facade;
    private final CatalogService catalogService;
    private final ConsentService consentService;
    private final CatalogMapper catalogMapper;
    private final StaffService staffService;

    /**
     * Profil de l'utilisateur connecté. Un administrateur est un gestionnaire, pas un élève : il n'a ni profil
     * élève, ni accords à donner, ni progression ; la réponse le signale ({@code admin = true}) et rien n'est créé.
     */
    public ProfileDTO me(AuthenticatedUser user) {
        List<String> roles = staffService.roles(user);
        if (!roles.contains(StaffService.ROLE_STUDENT)) {
            // Administrateur ou personnel d'établissement : pas de profil élève, rien n'est créé.
            return new ProfileDTO(user.id(), user.email(), null, null, List.of(), user.admin(), false, List.of(), roles);
        }
        StudentProfile profile = requireStudent(user);
        if (user.email() != null && !user.email().equals(profile.getEmail())) {
            facade.assignEmail(profile, user.email());
            profile = facade.save(profile);
        }
        return toResponse(profile, user);
    }

    /** Profil élève, créé au premier appel ; refusé pour un compte administrateur ou un personnel d'établissement. */
    public StudentProfile requireStudent(AuthenticatedUser user) {
        if (user.admin()) {
            throw ApiException.forbidden("Les comptes administrateurs n'ont pas d'espace élève");
        }
        if (staffService.isStaff(user)) {
            throw ApiException.forbidden("Les comptes enseignants n'ont pas d'espace élève");
        }
        return facade.find(user.id()).orElseGet(() -> bootstrap(user));
    }

    public ProfileDTO update(AuthenticatedUser user, UpdateProfileRequestDTO request) {
        StudentProfile profile = requireStudent(user);

        if (request.firstName() != null) {
            String firstName = request.firstName().trim();
            if (firstName.isEmpty()) {
                throw ApiException.badRequest("invalid_first_name", "Le prénom ne peut pas être vide");
            }
            profile.setFirstName(firstName);
        }

        if (request.gradeCode() != null && !request.gradeCode().equals(profile.getGradeCode())) {
            Grade grade = catalogService.findGrade(request.gradeCode())
                    .filter(Grade::isActive)
                    .orElseThrow(() -> ApiException.badRequest("invalid_grade", "Classe inconnue : " + request.gradeCode()));
            profile.setGradeCode(grade.getCode());
            if (request.subjectCodes() == null) {
                profile.setSubjectCodes(new LinkedHashSet<>(catalogService.defaultSubjectCodes(grade.getCode())));
            }
        }

        if (request.subjectCodes() != null) {
            if (profile.getGradeCode() == null) {
                throw ApiException.badRequest("grade_required", "Choisis d'abord ta classe");
            }
            Set<String> offered = catalogService.activeCurriculum(profile.getGradeCode()).stream()
                    .map(Subject::getCode).collect(Collectors.toSet());
            for (String code : request.subjectCodes()) {
                if (!offered.contains(code)) {
                    throw ApiException.badRequest("invalid_subject", "Matière non proposée dans ta classe : " + code);
                }
            }
            profile.setSubjectCodes(new LinkedHashSet<>(request.subjectCodes()));
        }

        return toResponse(facade.save(profile), user);
    }

    @Transactional(readOnly = true)
    public ProfileDTO toResponse(StudentProfile profile, AuthenticatedUser user) {
        Grade grade = catalogService.findGrade(profile.getGradeCode()).orElse(null);
        List<LegalDocumentSummaryDTO> pending = consentService.pending(user.id());
        boolean onboardingRequired = grade == null || profile.getFirstName() == null || profile.getFirstName().isBlank();
        return new ProfileDTO(user.id(), user.email(), profile.getFirstName(), catalogMapper.toRef(grade),
                followedSubjects(profile), user.admin(), onboardingRequired, pending, List.of(StaffService.ROLE_STUDENT));
    }

    /** Matières suivies, restreintes au programme actif de la classe et dans son ordre. */
    @Transactional(readOnly = true)
    public List<SubjectDTO> followedSubjects(StudentProfile profile) {
        return catalogService.activeCurriculum(profile.getGradeCode()).stream()
                .filter(s -> profile.getSubjectCodes().contains(s.getCode()))
                .map(catalogMapper::toResponse)
                .toList();
    }

    public void delete(java.util.UUID userId) {
        facade.deleteIfExists(userId);
    }

    private StudentProfile bootstrap(AuthenticatedUser user) {
        StudentProfile profile = new StudentProfile();
        profile.setUserId(user.id());
        facade.assignEmail(profile, user.email());
        String firstName = user.metadataString("first_name");
        if (firstName != null) {
            profile.setFirstName(firstName.length() > 60 ? firstName.substring(0, 60) : firstName);
        }
        catalogService.findActiveGrade(user.metadataString("grade")).ifPresent(grade -> {
            profile.setGradeCode(grade.getCode());
            profile.setSubjectCodes(new LinkedHashSet<>(catalogService.defaultSubjectCodes(grade.getCode())));
        });
        StudentProfile saved = facade.save(profile);
        consentService.importSignupConsents(user);
        return saved;
    }

    /** Matières connues indexées par code (utile aux autres services pour afficher un sujet). */
    @Transactional(readOnly = true)
    public Map<String, SubjectDTO> subjectDtos() {
        return catalogService.subjectsByCode().values().stream()
                .filter(Objects::nonNull)
                .map(catalogMapper::toResponse)
                .collect(Collectors.toMap(SubjectDTO::code, Function.identity()));
    }
}
