package com.akili.api.services;

import com.akili.api.data.facades.CatalogFacade;
import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.GradeSubject;
import com.akili.api.data.jpa.Subject;
import com.akili.api.exception.ApiException;
import com.akili.api.services.dto.CatalogDTO;
import com.akili.api.services.dto.CurriculumItemDTO;
import com.akili.api.services.dto.CurriculumRequestDTO;
import com.akili.api.services.dto.GradeDTO;
import com.akili.api.services.dto.GradeRequestDTO;
import com.akili.api.services.dto.SubjectDTO;
import com.akili.api.services.dto.SubjectRequestDTO;
import com.akili.api.services.mappers.CatalogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Catalogue pédagogique. Lecture publique (formulaire d'inscription, écrans élève) limitée aux éléments actifs ;
 * l'administration voit tout. Désactiver plutôt que supprimer : un élément utilisé ne peut pas être supprimé.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class CatalogService {

    private final CatalogFacade facade;
    private final CatalogMapper mapper;

    @Transactional(readOnly = true)
    public CatalogDTO publicCatalog() {
        Map<String, Subject> subjects = facade.subjectsByCode();
        Map<String, List<GradeSubject>> curricula = curricula();
        List<GradeDTO> grades = facade.activeGrades().stream()
                .map(g -> mapper.toResponse(g, curricula.getOrDefault(g.getCode(), List.of()).stream()
                        .filter(gs -> Optional.ofNullable(subjects.get(gs.getSubjectCode())).map(Subject::isActive).orElse(false))
                        .toList()))
                .toList();
        List<SubjectDTO> activeSubjects = facade.allSubjects().stream().filter(Subject::isActive).map(mapper::toResponse).toList();
        return new CatalogDTO(grades, activeSubjects);
    }

    /** Réordonne les classes : la liste doit contenir chaque classe une fois ; numérotation 10, 20, 30… */
    public CatalogDTO reorderGrades(List<String> codes) {
        List<Grade> grades = facade.allGrades();
        Map<String, Grade> byCode = grades.stream().collect(Collectors.toMap(Grade::getCode, g -> g));
        checkSameItems(codes, byCode.keySet());
        for (int i = 0; i < codes.size(); i++) {
            Grade grade = byCode.get(codes.get(i));
            grade.setSortOrder((i + 1) * 10);
            facade.save(grade);
        }
        return fullCatalog();
    }

    /** Réordonne les matières : la liste doit contenir chaque matière une fois ; numérotation 10, 20, 30… */
    public CatalogDTO reorderSubjects(List<String> codes) {
        Map<String, Subject> byCode = facade.subjectsByCode();
        checkSameItems(codes, byCode.keySet());
        for (int i = 0; i < codes.size(); i++) {
            Subject subject = byCode.get(codes.get(i));
            subject.setSortOrder((i + 1) * 10);
            facade.save(subject);
        }
        return fullCatalog();
    }

    private static void checkSameItems(List<String> codes, Set<String> existing) {
        if (codes.size() != existing.size() || !existing.equals(new HashSet<>(codes))) {
            throw ApiException.badRequest("order_mismatch",
                    "La liste a changé entre-temps : recharge la page puis réessaie");
        }
    }

    private static int nextSortOrder(List<Integer> current) {
        return current.stream().filter(java.util.Objects::nonNull).max(Integer::compare).orElse(0) + 10;
    }

    @Transactional(readOnly = true)
    public CatalogDTO fullCatalog() {
        Map<String, List<GradeSubject>> curricula = curricula();
        return new CatalogDTO(
                facade.allGrades().stream().map(g -> mapper.toResponse(g, curricula.getOrDefault(g.getCode(), List.of()))).toList(),
                facade.allSubjects().stream().map(mapper::toResponse).toList());
    }

    public GradeDTO createGrade(GradeRequestDTO request) {
        String code = request.code().trim();
        if (facade.gradeExists(code)) {
            throw ApiException.conflict("grade_exists", "La classe « " + code + " » existe déjà");
        }
        Grade grade = new Grade();
        grade.setCode(code);
        grade.setSortOrder(nextSortOrder(facade.allGrades().stream().map(Grade::getSortOrder).toList()));
        mapper.applyUpdates(grade, request);
        return mapper.toResponse(facade.save(grade), List.of());
    }

    /** Un code différent de celui de l'URL renomme la classe ; son programme et ses élèves suivent. */
    public GradeDTO updateGrade(String code, GradeRequestDTO request) {
        Grade grade = facade.getGrade(code);
        String newCode = request.code().trim();
        if (!newCode.equals(grade.getCode())) {
            if (!newCode.equalsIgnoreCase(grade.getCode()) && facade.gradeExists(newCode)) {
                throw ApiException.conflict("grade_exists", "La classe « " + newCode + " » existe déjà");
            }
            facade.renameGrade(grade.getCode(), newCode);
            grade = facade.getGrade(newCode);
        }
        mapper.applyUpdates(grade, request);
        return mapper.toResponse(facade.save(grade), facade.curriculum(grade.getCode()));
    }

    public void deleteGrade(String code) {
        Grade grade = facade.getGrade(code);
        if (facade.isGradeUsedByStudents(code)) {
            throw ApiException.conflict("grade_in_use", "Des élèves sont dans cette classe : désactive-la plutôt que de la supprimer");
        }
        facade.delete(grade);
    }

    /** Le code (clé technique, utilisée dans les URL et par les cours Supabase) est déduit du libellé. */
    public SubjectDTO createSubject(SubjectRequestDTO request) {
        String label = request.label().trim();
        if (facade.subjectLabelTaken(label, null)) {
            throw ApiException.conflict("subject_exists", "La matière « " + label + " » existe déjà");
        }
        Subject subject = new Subject();
        subject.setCode(uniqueSubjectCode(label));
        subject.setSortOrder(nextSortOrder(facade.allSubjects().stream().map(Subject::getSortOrder).toList()));
        mapper.applyUpdates(subject, request);
        return mapper.toResponse(facade.save(subject));
    }

    /** Le code ne change jamais : renommer une matière ne casse ni les cours ni les URL. */
    public SubjectDTO updateSubject(String code, SubjectRequestDTO request) {
        Subject subject = facade.getSubject(code);
        String label = request.label().trim();
        if (facade.subjectLabelTaken(label, code)) {
            throw ApiException.conflict("subject_exists", "La matière « " + label + " » existe déjà");
        }
        mapper.applyUpdates(subject, request);
        return mapper.toResponse(facade.save(subject));
    }

    /** « Physique-Chimie » → physique-chimie ; « Éducation musicale » → education-musicale ; suffixe -2, -3… si pris. */
    String uniqueSubjectCode(String label) {
        String base = slug(label);
        String code = base;
        for (int i = 2; facade.subjectExists(code); i++) {
            String suffix = "-" + i;
            code = base.substring(0, Math.min(base.length(), 40 - suffix.length())) + suffix;
        }
        return code;
    }

    public static String slug(String label) {
        String ascii = java.text.Normalizer.normalize(label, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (slug.length() > 40) {
            slug = slug.substring(0, 40).replaceAll("-+$", "");
        }
        return slug.isEmpty() ? "matiere" : slug;
    }

    public void deleteSubject(String code) {
        Subject subject = facade.getSubject(code);
        if (facade.isSubjectFollowedByStudents(code)) {
            throw ApiException.conflict("subject_in_use", "Des élèves suivent cette matière : désactive-la plutôt que de la supprimer");
        }
        facade.delete(subject);
    }

    /** Remplace le programme d'une classe ; l'ordre de la liste devient l'ordre d'affichage. */
    public GradeDTO replaceCurriculum(String gradeCode, CurriculumRequestDTO request) {
        Grade grade = facade.getGrade(gradeCode);
        Set<String> seen = new HashSet<>();
        List<GradeSubject> rows = new ArrayList<>();
        for (CurriculumItemDTO item : request.subjects()) {
            if (!facade.subjectExists(item.subjectCode())) {
                throw ApiException.badRequest("unknown_subject", "Matière inconnue : " + item.subjectCode());
            }
            if (!seen.add(item.subjectCode())) {
                throw ApiException.badRequest("duplicate_subject", "Matière en double : " + item.subjectCode());
            }
            GradeSubject row = new GradeSubject();
            row.setGradeCode(gradeCode);
            row.setSubjectCode(item.subjectCode());
            row.setSortOrder((rows.size() + 1) * 10);
            row.setDefaultSelected(item.defaultSelected());
            rows.add(row);
        }
        facade.replaceCurriculum(gradeCode, rows);
        return mapper.toResponse(grade, rows);
    }

    /** Classe active correspondant au code, insensible à la casse (« terminale » → Terminale). */
    @Transactional(readOnly = true)
    public Optional<Grade> findActiveGrade(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String wanted = code.trim();
        return facade.activeGrades().stream()
                .filter(g -> g.getCode().equalsIgnoreCase(wanted))
                .findFirst();
    }

    /** Programme actif d'une classe (matières actives seulement), dans l'ordre d'affichage. */
    @Transactional(readOnly = true)
    public List<Subject> activeCurriculum(String gradeCode) {
        if (gradeCode == null) {
            return List.of();
        }
        Map<String, Subject> subjects = facade.subjectsByCode();
        return facade.curriculum(gradeCode).stream()
                .map(gs -> subjects.get(gs.getSubjectCode()))
                .filter(s -> s != null && s.isActive())
                .toList();
    }

    @Transactional(readOnly = true)
    public Set<String> defaultSubjectCodes(String gradeCode) {
        if (gradeCode == null) {
            return Set.of();
        }
        Set<String> active = activeCurriculum(gradeCode).stream().map(Subject::getCode).collect(Collectors.toSet());
        return facade.curriculum(gradeCode).stream()
                .filter(GradeSubject::isDefaultSelected)
                .map(GradeSubject::getSubjectCode)
                .filter(active::contains)
                .collect(Collectors.toCollection(java.util.LinkedHashSet::new));
    }

    @Transactional(readOnly = true)
    public Optional<Grade> findGrade(String code) {
        return facade.findGrade(code);
    }

    @Transactional(readOnly = true)
    public Optional<Subject> findSubject(String code) {
        return facade.findSubject(code);
    }

    @Transactional(readOnly = true)
    public Map<String, Grade> allGradesByCode() {
        return facade.allGrades().stream().collect(Collectors.toMap(Grade::getCode, g -> g));
    }

    @Transactional(readOnly = true)
    public Map<String, Subject> subjectsByCode() {
        return facade.subjectsByCode();
    }

    private Map<String, List<GradeSubject>> curricula() {
        return facade.allGradeSubjects().stream().collect(Collectors.groupingBy(GradeSubject::getGradeCode));
    }
}
