package com.akili.api.services.session;

import com.akili.api.data.jpa.QuestionType;
import com.akili.api.data.jpa.SessionOption;
import com.akili.api.data.jpa.SessionQuestion;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerCheckerTest {

    private static SessionQuestion question(QuestionType type, String correct, List<String> accepted) {
        SessionQuestion question = new SessionQuestion();
        question.setType(type);
        question.setCorrectOption(correct);
        question.setAcceptedAnswers(new ArrayList<>(accepted));
        question.setOptions(new ArrayList<>(List.of(new SessionOption("a", "Paris"), new SessionOption("b", "Lyon"))));
        return question;
    }

    @Test
    void shortAnswerIgnoresCaseAccentsSpacesAndSuperscripts() {
        SessionQuestion question = question(QuestionType.SHORT_ANSWER, null, List.of("(x-2)^2-1", "Révolution française"));

        assertThat(AnswerChecker.isCorrect(question, "(x − 2)² − 1")).isTrue();
        assertThat(AnswerChecker.isCorrect(question, "  revolution FRANCAISE. ")).isTrue();
        assertThat(AnswerChecker.isCorrect(question, "(x-2)^2+1")).isFalse();
        assertThat(AnswerChecker.isCorrect(question, "   ")).isFalse();
    }

    @Test
    void multipleChoiceComparesOptionKeys() {
        SessionQuestion question = question(QuestionType.MULTIPLE_CHOICE, "a", List.of());

        assertThat(AnswerChecker.isCorrect(question, "A")).isTrue();
        assertThat(AnswerChecker.isCorrect(question, "b")).isFalse();
        assertThat(AnswerChecker.correctAnswerLabel(question)).isEqualTo("Paris");
    }

    @Test
    void trueFalseAcceptsFrenchAndEnglishWords() {
        SessionQuestion question = question(QuestionType.TRUE_FALSE, "false", List.of());

        assertThat(AnswerChecker.isCorrect(question, "Faux")).isTrue();
        assertThat(AnswerChecker.isCorrect(question, "false")).isTrue();
        assertThat(AnswerChecker.isCorrect(question, "vrai")).isFalse();
        assertThat(AnswerChecker.isCorrect(question, "peut-être")).isFalse();
        assertThat(AnswerChecker.correctAnswerLabel(question)).isEqualTo("Faux");
    }
}
