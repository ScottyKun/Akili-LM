package com.akili.api.services;

import com.akili.api.data.facades.AdaptationFacade;
import com.akili.api.data.facades.ProfileFacade;
import com.akili.api.data.jpa.StaffMember;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.repository.EstablishmentRepository;
import com.akili.api.data.repository.StaffMemberRepository;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.AdaptationCatalogDTO;
import com.akili.api.services.dto.AdaptationHistoryDTO;
import com.akili.api.services.dto.StudentAdaptationDTO;
import com.akili.api.services.dto.TeacherAccountDTO;
import com.akili.api.services.dto.TeacherStudentDTO;
import com.akili.api.services.dto.UpdateStudentAdaptationRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Espace enseignant spécialisé : élèves suivis et saisie de leur profil d'adaptation.
 * Un enseignant ne voit que les élèves qu'il suit, dans un établissement où il exerce.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class TeacherService {

    private final StaffService staffService;
    private final StaffMemberRepository staffRepository;
    private final EstablishmentRepository establishmentRepository;
    private final ProfileFacade profileFacade;
    private final AdaptationFacade adaptationFacade;
    private final AdaptationService adaptationService;

    public TeacherAccountDTO account(AuthenticatedUser user) {
        List<StaffMember> memberships = staffService.requireSpecialistTeacher(user);
        String displayName = memberships.stream().map(StaffMember::getDisplayName).filter(Objects::nonNull).findFirst().orElse(null);
        return new TeacherAccountDTO(user.email(), displayName,
                memberships.stream().map(m -> m.getEstablishment().getName()).distinct().toList());
    }

    public List<TeacherStudentDTO> students(AuthenticatedUser user) {
        staffService.requireSpecialistTeacher(user);
        List<StudentProfile> students = staffRepository.studentsFollowedBy(user.id()).stream()
                .map(profileFacade::find).flatMap(java.util.Optional::stream)
                .toList();
        List<UUID> ids = students.stream().map(StudentProfile::getUserId).toList();
        Map<UUID, Boolean> enabled = adaptationFacade.enabledFlags(ids);
        Map<UUID, List<String>> labels = adaptationFacade.profileLabels(ids);
        Map<UUID, String> establishments = establishmentRepository.findAllById(
                        students.stream().map(StudentProfile::getEstablishmentId).filter(Objects::nonNull).distinct().toList())
                .stream().collect(Collectors.toMap(e -> e.getId(), e -> e.getName()));
        return students.stream()
                .map(s -> new TeacherStudentDTO(s.getUserId(), s.getFirstName(), s.getGradeCode(),
                        s.getEstablishmentId() == null ? null : establishments.get(s.getEstablishmentId()),
                        enabled.getOrDefault(s.getUserId(), false), labels.getOrDefault(s.getUserId(), List.of())))
                .sorted(Comparator.comparing(TeacherStudentDTO::firstName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
    }

    public AdaptationCatalogDTO catalog(AuthenticatedUser user, UUID studentId) {
        staffService.requireSpecialistTeacher(user);
        UUID establishmentId = studentId == null ? null : requireFollowed(user, studentId).getEstablishmentId();
        return adaptationService.catalog(establishmentId);
    }

    public StudentAdaptationDTO adaptation(AuthenticatedUser user, UUID studentId) {
        staffService.requireSpecialistTeacher(user);
        return adaptationService.view(requireFollowed(user, studentId));
    }

    public StudentAdaptationDTO update(AuthenticatedUser user, UUID studentId, UpdateStudentAdaptationRequestDTO request) {
        staffService.requireSpecialistTeacher(user);
        return adaptationService.update(requireFollowed(user, studentId), request, user.id(), user.email());
    }

    public List<AdaptationHistoryDTO> history(AuthenticatedUser user, UUID studentId) {
        staffService.requireSpecialistTeacher(user);
        return adaptationService.history(requireFollowed(user, studentId).getUserId());
    }

    /** Même réponse pour un élève inexistant et un élève non suivi : on ne révèle pas qui est inscrit. */
    private StudentProfile requireFollowed(AuthenticatedUser user, UUID studentId) {
        if (!staffRepository.follows(user.id(), studentId)) {
            throw ApiException.notFound("Élève introuvable dans ta liste");
        }
        return profileFacade.find(studentId).orElseThrow(() -> ApiException.notFound("Élève introuvable dans ta liste"));
    }
}
