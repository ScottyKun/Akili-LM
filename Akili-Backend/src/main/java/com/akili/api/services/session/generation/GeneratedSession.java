package com.akili.api.services.session.generation;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Réponse brute d'un générateur (format JSON documenté dans docs/generation-seances.md). Validée ensuite par
 * {@link GeneratedSessionSanitizer}. Les alias couvrent les variantes fréquentes des petits modèles locaux
 * (snake_case, clés en français).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeneratedSession(
        @JsonAlias({"titre", "name", "nom"}) String title,
        @JsonAlias({"questions_list", "questionList", "items", "exercices", "exercises"}) List<Question> questions
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Question(
            @JsonAlias({"question_type", "questionType", "kind"}) String type,
            @JsonAlias({"question", "enonce", "énoncé", "statement"}) String prompt,
            @JsonAlias({"choices", "choix", "propositions"}) List<Option> options,
            @JsonAlias({"correct_option", "correctAnswer", "correct_answer", "answer", "reponse", "réponse", "bonne_reponse"})
            String correctOption,
            @JsonAlias({"accepted_answers", "answers", "reponses", "réponses", "reponses_acceptees"}) List<String> acceptedAnswers,
            @JsonAlias({"indice", "clue"}) String hint,
            @JsonAlias({"explication", "justification"}) String explanation
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Option(@JsonAlias({"id", "label", "letter", "lettre"}) String key,
                         @JsonAlias({"value", "texte", "content"}) String text) {
    }
}
