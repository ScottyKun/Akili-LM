package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Réponse de l'élève à une question, dans une tentative. {@code locked} : la question ne peut plus être modifiée. */
@Getter
@Setter
@Entity
@Table(name = "session_answers")
public class SessionAnswer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private SessionAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private SessionQuestion question;

    @Column(name = "answer", length = 1000)
    private String answer;

    @Column(name = "correct", nullable = false)
    private boolean correct;

    @Column(name = "tries", nullable = false)
    private int tries;

    @Column(name = "hint_used", nullable = false)
    private boolean hintUsed;

    /** L'élève a passé la question ou épuisé ses essais : la réponse lui a été montrée. */
    @Column(name = "revealed", nullable = false)
    private boolean revealed;

    @Column(name = "locked", nullable = false)
    private boolean locked;

    @Column(name = "answered_at")
    private Instant answeredAt;
}
