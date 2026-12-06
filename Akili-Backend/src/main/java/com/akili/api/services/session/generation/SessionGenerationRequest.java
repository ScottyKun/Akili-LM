package com.akili.api.services.session.generation;

/**
 * Tout ce dont un générateur a besoin. {@code systemPrompt} / {@code userPrompt} sont prêts à l'emploi
 * (cf. {@link SessionPrompt}) : un workflow n8n peut les passer tels quels à son nœud LLM.
 */
public record SessionGenerationRequest(
        int questionCount,
        String gradeLabel,
        String subjectLabel,
        String courseTitle,
        String content,
        String systemPrompt,
        String userPrompt
) {
}
