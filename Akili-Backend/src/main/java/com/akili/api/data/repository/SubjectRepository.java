package com.akili.api.data.repository;

import com.akili.api.data.jpa.Subject;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, String> {

    List<Subject> findAllByOrderBySortOrderAsc();

    List<Subject> findAllByActiveTrueOrderBySortOrderAsc();

    boolean existsByLabelIgnoreCase(String label);

    boolean existsByLabelIgnoreCaseAndCodeNot(String label, String code);
}
