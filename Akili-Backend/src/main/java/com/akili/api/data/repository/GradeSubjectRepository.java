package com.akili.api.data.repository;

import com.akili.api.data.jpa.GradeSubject;
import com.akili.api.data.jpa.GradeSubjectId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GradeSubjectRepository extends JpaRepository<GradeSubject, GradeSubjectId> {

    List<GradeSubject> findAllByOrderByGradeCodeAscSortOrderAsc();

    List<GradeSubject> findAllByGradeCodeOrderBySortOrderAsc(String gradeCode);

    boolean existsBySubjectCode(String subjectCode);

    @Modifying
    @Query("delete from GradeSubject gs where gs.gradeCode = :gradeCode")
    void deleteAllByGradeCode(@Param("gradeCode") String gradeCode);
}
