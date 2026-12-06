package com.akili.api.data.facades;

import com.akili.api.data.jpa.Grade;
import com.akili.api.data.jpa.GradeSubject;
import com.akili.api.data.jpa.Subject;
import com.akili.api.data.repository.GradeRepository;
import com.akili.api.data.repository.GradeSubjectRepository;
import com.akili.api.data.repository.StudentProfileRepository;
import com.akili.api.data.repository.SubjectRepository;
import com.akili.api.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CatalogFacade {

    private final GradeRepository gradeRepository;
    private final SubjectRepository subjectRepository;
    private final GradeSubjectRepository gradeSubjectRepository;
    private final StudentProfileRepository studentProfileRepository;

    public List<Grade> allGrades() {
        return gradeRepository.findAllByOrderBySortOrderAsc();
    }

    public List<Grade> activeGrades() {
        return gradeRepository.findAllByActiveTrueOrderBySortOrderAsc();
    }

    public Optional<Grade> findGrade(String code) {
        return code == null ? Optional.empty() : gradeRepository.findById(code);
    }

    public Grade getGrade(String code) {
        return findGrade(code).orElseThrow(() -> ApiException.notFound("Classe introuvable : " + code));
    }

    public boolean gradeExists(String code) {
        return gradeRepository.existsByCodeIgnoreCase(code);
    }

    public void renameGrade(String oldCode, String newCode) {
        gradeRepository.rename(oldCode, newCode);
    }

    public List<Subject> allSubjects() {
        return subjectRepository.findAllByOrderBySortOrderAsc();
    }

    public Map<String, Subject> subjectsByCode() {
        return allSubjects().stream().collect(Collectors.toMap(Subject::getCode, Function.identity()));
    }

    public Optional<Subject> findSubject(String code) {
        return code == null ? Optional.empty() : subjectRepository.findById(code);
    }

    public Subject getSubject(String code) {
        return findSubject(code).orElseThrow(() -> ApiException.notFound("Matière introuvable : " + code));
    }

    public boolean subjectExists(String code) {
        return subjectRepository.existsById(code);
    }

    /** Libellé déjà pris (insensible à la casse), en ignorant la matière {@code exceptCode} si elle est fournie. */
    public boolean subjectLabelTaken(String label, String exceptCode) {
        return exceptCode == null
                ? subjectRepository.existsByLabelIgnoreCase(label)
                : subjectRepository.existsByLabelIgnoreCaseAndCodeNot(label, exceptCode);
    }

    public List<GradeSubject> allGradeSubjects() {
        return gradeSubjectRepository.findAllByOrderByGradeCodeAscSortOrderAsc();
    }

    public List<GradeSubject> curriculum(String gradeCode) {
        return gradeSubjectRepository.findAllByGradeCodeOrderBySortOrderAsc(gradeCode);
    }

    public boolean isSubjectInAnyCurriculum(String subjectCode) {
        return gradeSubjectRepository.existsBySubjectCode(subjectCode);
    }

    public boolean isGradeUsedByStudents(String gradeCode) {
        return studentProfileRepository.existsByGradeCode(gradeCode);
    }

    public boolean isSubjectFollowedByStudents(String subjectCode) {
        return studentProfileRepository.isSubjectFollowed(subjectCode);
    }

    public Grade save(Grade grade) {
        return gradeRepository.save(grade);
    }

    public Subject save(Subject subject) {
        return subjectRepository.save(subject);
    }

    public void delete(Grade grade) {
        gradeRepository.delete(grade);
    }

    public void delete(Subject subject) {
        subjectRepository.delete(subject);
    }

    public void replaceCurriculum(String gradeCode, List<GradeSubject> rows) {
        gradeSubjectRepository.deleteAllByGradeCode(gradeCode);
        gradeSubjectRepository.flush();
        gradeSubjectRepository.saveAll(rows);
    }
}
