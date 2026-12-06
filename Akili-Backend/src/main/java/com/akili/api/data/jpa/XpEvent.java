package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/** Ligne du journal des XP. Le total d'un élève est la somme de ses lignes. */
@Getter
@Setter
@Entity
@Table(name = "xp_events")
@EntityListeners(AuditingEntityListener.class)
public class XpEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "amount", nullable = false)
    private Integer amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 40)
    private XpReason reason;

    @Column(name = "subject_code", length = 40)
    private String subjectCode;

    @Column(name = "attempt_id")
    private UUID attemptId;

    /** Quiz du Studio (public.quizzes.id) à l'origine des XP ; pas de clé étrangère (schéma Supabase). */
    @Column(name = "quiz_id")
    private UUID quizId;

    @Column(name = "note", length = 255)
    private String note;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
