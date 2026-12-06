package com.akili.api.data.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** Version publiée d'un document juridique. Une version publiée n'est jamais modifiée : on en publie une nouvelle. */
@Getter
@Setter
@Entity
@Table(name = "legal_documents")
public class LegalDocument extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private LegalDocumentType type;

    @Column(name = "version", nullable = false, length = 30)
    private String version;

    @Column(name = "title", nullable = false, length = 120)
    private String title;

    /** Texte en Markdown. */
    @Column(name = "content", nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;
}
