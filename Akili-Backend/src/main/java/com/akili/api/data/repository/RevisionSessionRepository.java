package com.akili.api.data.repository;

import com.akili.api.data.jpa.RevisionSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RevisionSessionRepository extends JpaRepository<RevisionSession, UUID> {

    Optional<RevisionSession> findByIdAndUserId(UUID id, UUID userId);

    List<RevisionSession> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    List<RevisionSession> findAllByUserIdAndNotebookIdOrderByCreatedAtDesc(UUID userId, UUID notebookId);

    long countByUserIdAndCreatedAtAfter(UUID userId, Instant after);

    @Query("select distinct s from RevisionSession s left join fetch s.questions where s.userId = :userId order by s.createdAt desc")
    List<RevisionSession> findAllWithQuestionsByUserId(@Param("userId") UUID userId);

    void deleteAllByUserId(UUID userId);
}
