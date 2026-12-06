package com.akili.api.data.repository;

import com.akili.api.data.jpa.StudentProfile;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StudentProfileRepository extends JpaRepository<StudentProfile, UUID> {

    boolean existsByGradeCode(String gradeCode);

    java.util.Optional<StudentProfile> findByEmailIgnoreCase(String email);

    java.util.List<StudentProfile> findByEstablishmentIdOrderByFirstNameAsc(UUID establishmentId);

    long countByEstablishmentId(UUID establishmentId);

    java.util.List<StudentProfile> findAllByOrderByCreatedAtDesc();

    @Query("select p.gradeCode as gradeCode, count(p) as students from StudentProfile p group by p.gradeCode")
    java.util.List<GradeCount> countByGrade();

    interface GradeCount {
        String getGradeCode();

        long getStudents();
    }

    /** Retire l'email des autres profils qui le portent (compte Supabase supprimé puis recréé). */
    @Modifying(flushAutomatically = true)
    @Query("update StudentProfile p set p.email = null where lower(p.email) = lower(:email) and p.userId <> :userId")
    int releaseEmail(@Param("email") String email, @Param("userId") UUID userId);

    @Query(value = "select exists(select 1 from akili.student_subjects where subject_code = :code)", nativeQuery = true)
    boolean isSubjectFollowed(@Param("code") String subjectCode);
}
