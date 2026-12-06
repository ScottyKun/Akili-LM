package com.akili.api.services;

import com.akili.api.data.facades.ProfileFacade;
import com.akili.api.data.jpa.Establishment;
import com.akili.api.data.jpa.StaffMember;
import com.akili.api.data.jpa.StaffRole;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.data.repository.EstablishmentRepository;
import com.akili.api.data.repository.StaffMemberRepository;
import com.akili.api.data.repository.StudentProfileRepository;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.AttachStudentRequestDTO;
import com.akili.api.services.dto.EstablishmentDTO;
import com.akili.api.services.dto.EstablishmentDetailDTO;
import com.akili.api.services.dto.EstablishmentRequestDTO;
import com.akili.api.services.dto.EstablishmentStudentDTO;
import com.akili.api.services.dto.FollowedStudentsRequestDTO;
import com.akili.api.services.dto.InviteStaffRequestDTO;
import com.akili.api.services.dto.StaffMemberDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Gestion des établissements par l'administration : création, personnels invités par email, élèves rattachés,
 * élèves suivis par chaque enseignant spécialisé. L'administration ne voit jamais les troubles d'un élève,
 * seulement « adaptation active : oui / non ».
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AdminEstablishmentService {

    private final EstablishmentRepository establishments;
    private final StaffMemberRepository staff;
    private final StudentProfileRepository students;
    private final ProfileFacade profileFacade;
    private final AdaptationService adaptationService;

    @Transactional(readOnly = true)
    public List<EstablishmentDTO> list() {
        return establishments.findAllByOrderByNameAsc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public EstablishmentDetailDTO detail(UUID id) {
        Establishment establishment = require(id);
        Set<UUID> active = adaptationService.usersWithActiveAdaptation();
        List<StaffMemberDTO> members = staff.findByEstablishment(id).stream()
                .map(m -> new StaffMemberDTO(m.getId(), m.getRole(), m.getEmail(), m.getDisplayName(), m.getUserId() != null,
                        m.getRole() == StaffRole.SPECIALIST_TEACHER ? staff.followedStudentIds(m.getId()) : List.of()))
                .toList();
        List<EstablishmentStudentDTO> pupils = students.findByEstablishmentIdOrderByFirstNameAsc(id).stream()
                .map(s -> new EstablishmentStudentDTO(s.getUserId(), s.getFirstName(), s.getEmail(), s.getGradeCode(),
                        active.contains(s.getUserId())))
                .toList();
        return new EstablishmentDetailDTO(toDto(establishment), members, pupils);
    }

    public EstablishmentDTO create(EstablishmentRequestDTO request) {
        String name = request.name().trim();
        String city = blankToNull(request.city());
        if (establishments.existsByNameAndCity(name, city, null)) {
            throw ApiException.conflict("establishment_exists", "Cet établissement existe déjà");
        }
        Establishment establishment = new Establishment();
        establishment.setId(UUID.randomUUID());
        establishment.setName(name);
        establishment.setCity(city);
        establishment.setActive(request.active() == null || request.active());
        return toDto(establishments.save(establishment));
    }

    public EstablishmentDTO update(UUID id, EstablishmentRequestDTO request) {
        Establishment establishment = require(id);
        String name = request.name().trim();
        String city = blankToNull(request.city());
        if (establishments.existsByNameAndCity(name, city, id)) {
            throw ApiException.conflict("establishment_exists", "Un autre établissement porte déjà ce nom");
        }
        establishment.setName(name);
        establishment.setCity(city);
        if (request.active() != null) {
            establishment.setActive(request.active());
        }
        return toDto(establishments.save(establishment));
    }

    /** Supprime l'établissement et ses personnels ; les élèves restent inscrits, sans établissement. */
    public void delete(UUID id) {
        establishments.delete(require(id));
    }

    // --- Personnels ----------------------------------------------------------------------------------

    public EstablishmentDetailDTO invite(UUID establishmentId, InviteStaffRequestDTO request) {
        Establishment establishment = require(establishmentId);
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (staff.existsInvitation(establishmentId, request.role(), email)) {
            throw ApiException.conflict("staff_exists", "Cette personne a déjà ce rôle dans l'établissement");
        }
        if (students.findByEmailIgnoreCase(email).isPresent()) {
            throw ApiException.conflict("email_is_student",
                    "Cet email est celui d'un compte élève : un personnel doit utiliser un compte à part");
        }
        StaffMember member = new StaffMember();
        member.setId(UUID.randomUUID());
        member.setEstablishment(establishment);
        member.setRole(request.role());
        member.setEmail(email);
        member.setDisplayName(blankToNull(request.displayName()));
        staff.save(member);
        return detail(establishmentId);
    }

    public EstablishmentDetailDTO removeStaff(UUID establishmentId, UUID staffId) {
        StaffMember member = requireStaff(establishmentId, staffId);
        staff.delete(member);
        return detail(establishmentId);
    }

    /** Remplace la liste des élèves suivis par un enseignant spécialisé (élèves de l'établissement uniquement). */
    public EstablishmentDetailDTO setFollowedStudents(UUID establishmentId, UUID staffId, FollowedStudentsRequestDTO request) {
        StaffMember member = requireStaff(establishmentId, staffId);
        if (member.getRole() != StaffRole.SPECIALIST_TEACHER) {
            throw ApiException.badRequest("not_a_teacher", "Seul un enseignant spécialisé suit des élèves");
        }
        Set<UUID> ids = new HashSet<>(request.userIds());
        for (UUID id : ids) {
            StudentProfile student = profileFacade.find(id)
                    .orElseThrow(() -> ApiException.badRequest("invalid_student", "Élève introuvable"));
            if (!establishmentId.equals(student.getEstablishmentId())) {
                throw ApiException.badRequest("invalid_student", "Cet élève n'est pas rattaché à l'établissement");
            }
        }
        staff.clearFollowedStudents(staffId);
        ids.forEach(id -> staff.follow(staffId, id));
        return detail(establishmentId);
    }

    // --- Élèves --------------------------------------------------------------------------------------

    public EstablishmentDetailDTO attachStudent(UUID establishmentId, AttachStudentRequestDTO request) {
        require(establishmentId);
        StudentProfile student = students.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> ApiException.badRequest("student_not_found",
                        "Aucun élève inscrit avec cet email : l'élève doit d'abord créer son compte Akili"));
        if (student.getEstablishmentId() != null && !student.getEstablishmentId().equals(establishmentId)) {
            staff.unfollowInEstablishment(student.getEstablishmentId(), student.getUserId());
        }
        student.setEstablishmentId(establishmentId);
        profileFacade.save(student);
        return detail(establishmentId);
    }

    public EstablishmentDetailDTO detachStudent(UUID establishmentId, UUID userId) {
        StudentProfile student = profileFacade.find(userId)
                .filter(s -> establishmentId.equals(s.getEstablishmentId()))
                .orElseThrow(() -> ApiException.notFound("Élève introuvable dans cet établissement"));
        staff.unfollowInEstablishment(establishmentId, userId);
        student.setEstablishmentId(null);
        profileFacade.save(student);
        return detail(establishmentId);
    }

    // --- Utilitaires ---------------------------------------------------------------------------------

    private Establishment require(UUID id) {
        return establishments.findById(id).orElseThrow(() -> ApiException.notFound("Établissement introuvable"));
    }

    private StaffMember requireStaff(UUID establishmentId, UUID staffId) {
        return staff.findById(staffId)
                .filter(m -> m.getEstablishment().getId().equals(establishmentId))
                .orElseThrow(() -> ApiException.notFound("Personnel introuvable dans cet établissement"));
    }

    private EstablishmentDTO toDto(Establishment e) {
        return new EstablishmentDTO(e.getId(), e.getName(), e.getCity(), e.isActive(),
                staff.countByEstablishmentId(e.getId()), students.countByEstablishmentId(e.getId()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
