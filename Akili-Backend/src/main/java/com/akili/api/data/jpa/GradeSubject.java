package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Ligne du programme : la matière {@code subjectCode} est proposée en classe {@code gradeCode}. */
@Getter
@Setter
@Entity
@IdClass(GradeSubjectId.class)
@Table(name = "grade_subjects")
public class GradeSubject {

    @Id
    @Column(name = "grade_code", nullable = false, length = 20)
    private String gradeCode;

    @Id
    @Column(name = "subject_code", nullable = false, length = 40)
    private String subjectCode;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    /** Cochée d'office pour un nouvel élève de cette classe (faux pour les spécialités). */
    @Column(name = "default_selected", nullable = false)
    private boolean defaultSelected = true;
}
