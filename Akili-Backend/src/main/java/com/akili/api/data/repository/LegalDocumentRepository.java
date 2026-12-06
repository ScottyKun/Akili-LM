package com.akili.api.data.repository;

import com.akili.api.data.jpa.LegalDocument;
import com.akili.api.data.jpa.LegalDocumentType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {

    List<LegalDocument> findAllByOrderByTypeAscPublishedAtDesc();

    Optional<LegalDocument> findFirstByTypeOrderByPublishedAtDesc(LegalDocumentType type);

    boolean existsByTypeAndVersion(LegalDocumentType type, String version);
}
