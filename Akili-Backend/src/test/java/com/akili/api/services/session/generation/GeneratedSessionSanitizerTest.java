package com.akili.api.services.session.generation;

import com.akili.api.data.jpa.QuestionType;
import com.akili.api.data.jpa.SessionQuestion;
import com.akili.api.exception.ApiException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeneratedSessionSanitizerTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void keepsValidQuestionsAndNormalizesThem() {
        GeneratedSession raw = GeneratedSessionParser.parse(json, """
                Voici le quiz :
                ```json
                {"title": "  <b>Les fonctions</b> ",
                 "questions": [
                   {"type": "qcm", "prompt": "Forme canonique ?", "options": [{"key": "A", "text": "(x-2)^2-1"}, {"key": "B", "text": "x^2"}], "correctOption": "B", "hint": "Complète le carré", "explanation": "Car..."},
                   {"type": "TRUE_FALSE", "prompt": "Δ < 0 : deux racines ?", "correctOption": "faux"},
                   {"type": "SHORT_ANSWER", "prompt": "Racines de x^2-1 ?", "acceptedAnswers": ["1 et -1", "-1 et 1", "1 et -1"]}
                 ]}
                ```""");

        GeneratedSessionSanitizer.Result result = GeneratedSessionSanitizer.sanitize(raw, 3, "Révision");

        assertThat(result.title()).isEqualTo("Les fonctions");
        List<SessionQuestion> questions = result.questions();
        assertThat(questions).hasSize(3);
        assertThat(questions.get(0).getType()).isEqualTo(QuestionType.MULTIPLE_CHOICE);
        assertThat(questions.get(0).getOptions()).extracting(o -> o.getKey()).containsExactly("a", "b");
        assertThat(questions.get(0).getCorrectOption()).isEqualTo("b");
        assertThat(questions.get(1).getCorrectOption()).isEqualTo("false");
        assertThat(questions.get(2).getAcceptedAnswers()).containsExactly("1 et -1", "-1 et 1");
    }

    @Test
    void dropsInconsistentQuestions() {
        GeneratedSession raw = new GeneratedSession(null, List.of(
                new GeneratedSession.Question("MULTIPLE_CHOICE", "Sans bonne réponse", List.of(
                        new GeneratedSession.Option("a", "x"), new GeneratedSession.Option("b", "y")), "z", null, null, null),
                new GeneratedSession.Question("MULTIPLE_CHOICE", "Une seule option", List.of(
                        new GeneratedSession.Option("a", "x")), "a", null, null, null),
                new GeneratedSession.Question("ESSAY", "Type inconnu", null, null, null, null, null),
                new GeneratedSession.Question("TRUE_FALSE", "Valide", null, "true", null, null, null)));

        GeneratedSessionSanitizer.Result result = GeneratedSessionSanitizer.sanitize(raw, 2, "Révision — Cours");

        assertThat(result.questions()).hasSize(1);
        assertThat(result.title()).isEqualTo("Révision — Cours");
    }

    @Test
    void tooFewValidQuestionsIsRejected() {
        GeneratedSession raw = new GeneratedSession("T", List.of(
                new GeneratedSession.Question("SHORT_ANSWER", "Sans réponse acceptée", null, null, List.of(), null, null)));

        assertThatThrownBy(() -> GeneratedSessionSanitizer.sanitize(raw, 1, "T"))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("generation_invalid");
    }

    @Test
    void rejectsGarbage() {
        assertThatThrownBy(() -> GeneratedSessionParser.parse(json, "désolé, je ne peux pas"))
                .isInstanceOf(ApiException.class);
    }
}
