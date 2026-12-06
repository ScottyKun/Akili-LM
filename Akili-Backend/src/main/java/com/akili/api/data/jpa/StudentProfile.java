package com.akili.api.data.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/** Profil élève, rattaché au compte Supabase par {@code userId} (= auth.users.id). */
@Getter
@Setter
@Entity
@Table(name = "student_profiles")
public class StudentProfile extends AuditableEntity {

    @Id
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    /** Email du compte (celui du parent), recopié depuis le JWT pour l'écran d'administration. */
    @Column(name = "email", length = 320)
    private String email;

    @Column(name = "first_name", length = 60)
    private String firstName;

    /** Code de la classe, null tant que l'élève ne l'a pas choisie. */
    @Column(name = "grade_code", length = 20)
    private String gradeCode;

    /** Établissement de rattachement (null : élève inscrit seul). */
    @Column(name = "establishment_id")
    private UUID establishmentId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "student_subjects", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "subject_code", nullable = false, length = 40)
    private Set<String> subjectCodes = new LinkedHashSet<>();
}
