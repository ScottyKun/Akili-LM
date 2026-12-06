package com.akili.api.data.repository;

import com.akili.api.data.jpa.Consent;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ConsentRepository extends JpaRepository<Consent, UUID> {

    @Query("select c from Consent c join fetch c.document where c.userId = :userId order by c.acceptedAt desc")
    List<Consent> findAllByUserIdWithDocument(@Param("userId") UUID userId);

    @Query("select c.document.id from Consent c where c.userId = :userId")
    Set<UUID> findAcceptedDocumentIds(@Param("userId") UUID userId);

    void deleteAllByUserId(UUID userId);
}
