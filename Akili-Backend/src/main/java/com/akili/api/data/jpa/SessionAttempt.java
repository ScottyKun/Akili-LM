package com.akili.api.data.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "session_attempts")
public class SessionAttempt extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private RevisionSession session;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AttemptStatus status;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "question_count", nullable = false)
    private Integer questionCount;

    @Column(name = "correct_count")
    private Integer correctCount;

    @Column(name = "score_percent")
    private Integer scorePercent;

    @Column(name = "xp_awarded")
    private Integer xpAwarded;

    @OneToMany(mappedBy = "attempt", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SessionAnswer> answers = new ArrayList<>();

    public Optional<SessionAnswer> answerFor(UUID questionId) {
        return answers.stream().filter(a -> a.getQuestion().getId().equals(questionId)).findFirst();
    }

    public SessionAnswer answerOrCreate(SessionQuestion question) {
        return answerFor(question.getId()).orElseGet(() -> {
            SessionAnswer answer = new SessionAnswer();
            answer.setAttempt(this);
            answer.setQuestion(question);
            answers.add(answer);
            return answer;
        });
    }
}
