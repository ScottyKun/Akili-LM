package com.akili.api.data.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "session_questions")
public class SessionQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private RevisionSession session;

    @Column(name = "position", nullable = false)
    private Integer position;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private QuestionType type;

    @Column(name = "prompt", nullable = false, length = 2000)
    private String prompt;

    /** QCM : clé de la bonne option ; vrai/faux : {@code true} ou {@code false} ; question ouverte : null. */
    @Column(name = "correct_option", length = 10)
    private String correctOption;

    @Column(name = "hint", length = 1000)
    private String hint;

    @Column(name = "explanation", length = 2000)
    private String explanation;

    @Column(name = "points", nullable = false)
    private Integer points = 1;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "session_question_options", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "position")
    private List<SessionOption> options = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "session_question_answers", joinColumns = @JoinColumn(name = "question_id"))
    @OrderColumn(name = "position")
    @Column(name = "answer", nullable = false, length = 300)
    private List<String> acceptedAnswers = new ArrayList<>();
}
