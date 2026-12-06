package com.akili.api.data.repository;

import com.akili.api.data.jpa.AttemptStatus;
import com.akili.api.data.jpa.SessionAttempt;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SessionAttemptRepository extends JpaRepository<SessionAttempt, UUID> {

    Optional<SessionAttempt> findByIdAndUserId(UUID id, UUID userId);

    /** Verrou en écriture : empêche deux clôtures simultanées d'une même tentative (double attribution d'XP). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from SessionAttempt a where a.id = :id and a.userId = :userId")
    Optional<SessionAttempt> findForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);

    Optional<SessionAttempt> findFirstBySessionIdAndUserIdAndStatusOrderByStartedAtDesc(UUID sessionId, UUID userId, AttemptStatus status);

    List<SessionAttempt> findAllBySessionIdInAndStatus(Collection<UUID> sessionIds, AttemptStatus status);

    List<SessionAttempt> findAllByUserIdOrderByStartedAtDesc(UUID userId);

    boolean existsBySessionIdAndUserIdAndStatusAndIdNot(UUID sessionId, UUID userId, AttemptStatus status, UUID excludedId);

    long countBySessionIdAndUserIdAndStatusAndCompletedAtAfter(UUID sessionId, UUID userId, AttemptStatus status, Instant after);

    long countByUserIdAndStatus(UUID userId, AttemptStatus status);

    /** Jours (dans le fuseau donné) où l'élève a terminé une séance ou un quiz, du plus récent au plus ancien. */
    @Query(value = """
            select day from (
                select cast((completed_at at time zone :zone) as date) as day
                from akili.session_attempts
                where user_id = :userId and status = 'COMPLETED' and completed_at is not null
                union
                select cast((created_at at time zone :zone) as date) as day
                from akili.xp_events
                where user_id = :userId and quiz_id is not null
            ) days
            order by day desc
            """, nativeQuery = true)
    List<LocalDate> findActivityDays(@Param("userId") UUID userId, @Param("zone") String zone);

    /** Par matière : nombre de séances terminées et score moyen. */
    @Query("""
            select s.subjectCode as subjectCode, count(a) as completed, avg(a.scorePercent) as averageScore
            from SessionAttempt a join a.session s
            where a.userId = :userId and a.status = com.akili.api.data.jpa.AttemptStatus.COMPLETED
            group by s.subjectCode
            """)
    List<SubjectAttemptStats> statsBySubject(@Param("userId") UUID userId);

    /** Par élève : séances terminées (écran d'administration). */
    @Query("""
            select a.userId as userId, count(a) as completed
            from SessionAttempt a
            where a.status = com.akili.api.data.jpa.AttemptStatus.COMPLETED
            group by a.userId
            """)
    List<UserCount> completedByUser();

    @Query("select count(a) from SessionAttempt a where a.status = com.akili.api.data.jpa.AttemptStatus.COMPLETED and a.completedAt > :since")
    long countCompletedSince(@Param("since") Instant since);

    interface SubjectAttemptStats {
        String getSubjectCode();

        long getCompleted();

        Double getAverageScore();
    }

    interface UserCount {
        UUID getUserId();

        long getCompleted();
    }

    void deleteAllByUserId(UUID userId);
}
