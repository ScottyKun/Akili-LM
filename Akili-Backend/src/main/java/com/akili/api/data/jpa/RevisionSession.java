package com.akili.api.data.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Séance de révision générée par le backend à partir d'un cours ({@code notebookId} = public.notebooks.id). */
@Getter
@Setter
@Entity
@Table(name = "revision_sessions")
public class RevisionSession extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "notebook_id", nullable = false)
    private UUID notebookId;

    @Column(name = "subject_code", length = 40)
    private String subjectCode;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    /** Générateur utilisé (n8n, openai-compatible…), pour diagnostiquer la qualité des questions. */
    @Column(name = "generator", nullable = false, length = 40)
    private String generator;

    @OneToMany(mappedBy = "session", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<SessionQuestion> questions = new ArrayList<>();

    public void addQuestion(SessionQuestion question) {
        question.setSession(this);
        question.setPosition(questions.size() + 1);
        questions.add(question);
    }
}
