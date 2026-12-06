package com.akili.api.data.repository;

import com.akili.api.data.jpa.StaffMember;
import com.akili.api.data.jpa.StaffRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StaffMemberRepository extends JpaRepository<StaffMember, UUID> {

    @Query("select s from StaffMember s join fetch s.establishment where s.userId = :userId")
    List<StaffMember> findByUserId(@Param("userId") UUID userId);

    @Query("select s from StaffMember s where s.userId is null and lower(s.email) = lower(:email)")
    List<StaffMember> findPendingInvitations(@Param("email") String email);

    @Query("select s from StaffMember s where s.establishment.id = :establishmentId order by s.role, lower(s.email)")
    List<StaffMember> findByEstablishment(@Param("establishmentId") UUID establishmentId);

    @Query("select count(s) > 0 from StaffMember s where s.establishment.id = :establishmentId and s.role = :role "
            + "and lower(s.email) = lower(:email)")
    boolean existsInvitation(@Param("establishmentId") UUID establishmentId, @Param("role") StaffRole role,
                             @Param("email") String email);

    @Query("select count(s) > 0 from StaffMember s where s.userId = :userId or lower(s.email) = lower(:email)")
    boolean isStaff(@Param("userId") UUID userId, @Param("email") String email);

    long countByEstablishmentId(UUID establishmentId);

    // --- Élèves suivis (table de liaison teacher_students) ---------------------------------------

    @Query(value = "select student_user_id from akili.teacher_students where staff_member_id = :staffId", nativeQuery = true)
    List<UUID> followedStudentIds(@Param("staffId") UUID staffMemberId);

    @Query(value = "select exists(select 1 from akili.teacher_students ts join akili.staff_members s on s.id = ts.staff_member_id "
            + "where s.user_id = :userId and s.role = 'SPECIALIST_TEACHER' and ts.student_user_id = :studentId)",
            nativeQuery = true)
    boolean follows(@Param("userId") UUID teacherUserId, @Param("studentId") UUID studentUserId);

    @Query(value = "select distinct ts.student_user_id from akili.teacher_students ts "
            + "join akili.staff_members s on s.id = ts.staff_member_id "
            + "where s.user_id = :userId and s.role = 'SPECIALIST_TEACHER'", nativeQuery = true)
    List<UUID> studentsFollowedBy(@Param("userId") UUID teacherUserId);

    @Modifying(flushAutomatically = true)
    @Query(value = "delete from akili.teacher_students where staff_member_id = :staffId", nativeQuery = true)
    int clearFollowedStudents(@Param("staffId") UUID staffMemberId);

    @Modifying(flushAutomatically = true)
    @Query(value = "insert into akili.teacher_students (staff_member_id, student_user_id) values (:staffId, :studentId) "
            + "on conflict do nothing", nativeQuery = true)
    int follow(@Param("staffId") UUID staffMemberId, @Param("studentId") UUID studentUserId);

    /** Un élève qui quitte l'établissement n'est plus suivi par ses personnels. */
    @Modifying(flushAutomatically = true)
    @Query(value = "delete from akili.teacher_students ts using akili.staff_members s "
            + "where s.id = ts.staff_member_id and s.establishment_id = :establishmentId and ts.student_user_id = :studentId",
            nativeQuery = true)
    int unfollowInEstablishment(@Param("establishmentId") UUID establishmentId, @Param("studentId") UUID studentUserId);
}
