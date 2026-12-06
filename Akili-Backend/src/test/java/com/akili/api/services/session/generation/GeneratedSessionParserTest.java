package com.akili.api.services.session.generation;

import com.akili.api.exception.ApiException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeneratedSessionParserTest {

    private final JsonMapper json = JsonMapper.builder().build();

    @Test
    void readsTheDocumentedFormatInsideAFencedBlock() {
        GeneratedSession session = GeneratedSessionParser.parse(json, """
                Voici la séance :
                ```json
                {"title": "T", "questions": [{"type": "TRUE_FALSE", "prompt": "P", "correctOption": "true"}]}
                ```""");

        assertThat(session.title()).isEqualTo("T");
        assertThat(session.questions()).hasSize(1);
    }

    @Test
    void unwrapsANestedSessionWithFrenchKeys() {
        GeneratedSession session = GeneratedSessionParser.parse(json, """
                {"seance": {"titre": "Les fractions", "quiz": [
                  {"type": "QCM", "question": "1/2 + 1/4 ?", "choix": ["3/4", "2/6"], "reponse": "3/4", "explication": "..."},
                  {"type": "SHORT_ANSWER", "question": "Dénominateur de 3/4 ?", "reponses": "4"}
                ]}}""");

        assertThat(session.title()).isEqualTo("Les fractions");
        assertThat(session.questions()).hasSize(2);
        GeneratedSession.Question mcq = session.questions().getFirst();
        assertThat(mcq.prompt()).isEqualTo("1/2 + 1/4 ?");
        assertThat(mcq.options()).extracting(GeneratedSession.Option::key).containsExactly("a", "b");
        assertThat(mcq.options()).extracting(GeneratedSession.Option::text).containsExactly("3/4", "2/6");
        assertThat(mcq.correctOption()).isEqualTo("3/4");
        assertThat(session.questions().get(1).acceptedAnswers()).containsExactly("4");
    }

    @Test
    void acceptsATopLevelArrayAndObjectOptionsAndBooleanAnswers() {
        GeneratedSession session = GeneratedSessionParser.parse(json, """
                [{"type": "MULTIPLE_CHOICE", "prompt": "P", "options": {"a": "x", "b": "y"}, "correctOption": "b"},
                 {"type": "TRUE_FALSE", "prompt": "Q", "correctOption": false}]""");

        assertThat(session.questions()).hasSize(2);
        assertThat(session.questions().getFirst().options()).extracting(GeneratedSession.Option::key).containsExactly("a", "b");
        assertThat(session.questions().get(1).correctOption()).isEqualTo("false");

        GeneratedSessionSanitizer.Result result = GeneratedSessionSanitizer.sanitize(session, 2, "Révision");
        assertThat(result.questions()).hasSize(2);
        assertThat(result.title()).isEqualTo("Révision");
    }

    @Test
    void rejectsAnObjectWithoutQuestions() {
        assertThatThrownBy(() -> GeneratedSessionParser.parse(json, "{\"title\": \"T\", \"resume\": \"Le cours parle de…\"}"))
                .isInstanceOf(ApiException.class)
                .extracting("code").isEqualTo("generation_invalid");
    }

    @Test
    void rejectsTextWithoutJson() {
        assertThatThrownBy(() -> GeneratedSessionParser.parse(json, "Désolé, je ne peux pas."))
                .extracting("code").isEqualTo("generation_invalid");
    }
}
