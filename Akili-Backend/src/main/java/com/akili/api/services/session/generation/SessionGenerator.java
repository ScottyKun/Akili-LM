package com.akili.api.services.session.generation;

/** Port de génération : n8n, API compatible OpenAI, ou désactivé. Choisi par {@code akili.quiz.generator}. */
public interface SessionGenerator {

    /** Identifiant stocké avec la séance ({@code n8n}, {@code openai-compatible:<modèle>}…). */
    String name();

    /** Faux si aucun générateur n'est configuré : la génération est refusée avant même de lire le cours. */
    default boolean available() {
        return true;
    }

    GeneratedSession generate(SessionGenerationRequest request);
}
