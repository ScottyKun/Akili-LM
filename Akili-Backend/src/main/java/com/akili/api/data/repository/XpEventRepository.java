package com.akili.api.data.repository;

import com.akili.api.data.jpa.XpEvent;
import com.akili.api.data.jpa.XpReason;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface XpEventRepository extends JpaRepository<XpEvent, UUID> {

    @Query("select coalesce(sum(e.amount), 0) from XpEvent e where e.userId = :userId")
    long totalXp(@Param("userId") UUID userId);

    @Query("select e.subjectCode as subjectCode, sum(e.amount) as xp from XpEvent e where e.userId = :userId group by e.subjectCode")
    List<SubjectXp> xpBySubject(@Param("userId") UUID userId);

    List<XpEvent> findTop10ByUserIdOrderByCreatedAtDesc(UUID userId);

    List<XpEvent> findAllByUserIdAndCreatedAtAfterOrderByCreatedAtAsc(UUID userId, Instant after);

    List<XpEvent> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    boolean existsByUserIdAndQuizId(UUID userId, UUID quizId);

    long countByUserIdAndQuizIdAndReasonAndCreatedAtAfter(UUID userId, UUID quizId, XpReason reason, Instant after);

    @Query("select count(e) from XpEvent e where e.quizId is not null and e.reason = com.akili.api.data.jpa.XpReason.ATTEMPT_COMPLETED and e.userId = :userId")
    long countQuizCompletions(@Param("userId") UUID userId);

    /** Par élève : XP total et dernière activité (écran d'administration). */
    @Query("select e.userId as userId, sum(e.amount) as xp, max(e.createdAt) as lastActivityAt from XpEvent e group by e.userId")
    List<UserXp> xpByUser();

    @Query("select count(distinct e.userId) from XpEvent e where e.createdAt > :since and e.reason <> com.akili.api.data.jpa.XpReason.ADMIN_ADJUSTMENT")
    long countActiveUsersSince(@Param("since") Instant since);

    @Query("select count(e) from XpEvent e where e.quizId is not null and e.reason = com.akili.api.data.jpa.XpReason.ATTEMPT_COMPLETED and e.createdAt > :since")
    long countQuizCompletionsSince(@Param("since") Instant since);

    interface SubjectXp {
        String getSubjectCode();

        long getXp();
    }

    interface UserXp {
        UUID getUserId();

        long getXp();

        Instant getLastActivityAt();
    }

    void deleteAllByUserId(UUID userId);
}
