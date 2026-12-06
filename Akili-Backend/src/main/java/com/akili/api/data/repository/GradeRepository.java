package com.akili.api.data.repository;

import com.akili.api.data.jpa.Grade;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface GradeRepository extends JpaRepository<Grade, String> {

    List<Grade> findAllByOrderBySortOrderAsc();

    List<Grade> findAllByActiveTrueOrderBySortOrderAsc();

    boolean existsByCodeIgnoreCase(String code);

    /** Renomme la clé : le programme et les élèves de la classe suivent (ON UPDATE CASCADE). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "update akili.grades set code = :newCode, updated_at = now() where code = :oldCode", nativeQuery = true)
    int rename(@Param("oldCode") String oldCode, @Param("newCode") String newCode);
}
