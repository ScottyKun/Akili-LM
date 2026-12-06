package com.akili.api.services.session;

import com.akili.api.data.jpa.QuestionType;
import com.akili.api.data.jpa.SessionOption;
import com.akili.api.data.jpa.SessionQuestion;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

/**
 * Correction des réponses, toujours côté serveur : le frontend ne reçoit jamais les bonnes réponses
 * avant d'avoir répondu (sinon les XP seraient trivialement trichables).
 */
public final class AnswerChecker {

    private static final Set<String> TRUE_WORDS = Set.of("true", "vrai", "v", "oui");
    private static final Set<String> FALSE_WORDS = Set.of("false", "faux", "f", "non");

    private AnswerChecker() {
    }

    public static boolean isCorrect(SessionQuestion question, String answer) {
        if (answer == null || answer.isBlank()) {
            return false;
        }
        return switch (question.getType()) {
            case MULTIPLE_CHOICE -> answer.trim().equalsIgnoreCase(question.getCorrectOption());
            case TRUE_FALSE -> {
                Boolean given = toBoolean(answer);
                Boolean expected = toBoolean(question.getCorrectOption());
                yield given != null && given.equals(expected);
            }
            case SHORT_ANSWER -> {
                String normalized = normalize(answer);
                yield question.getAcceptedAnswers().stream().map(AnswerChecker::normalize).anyMatch(normalized::equals);
            }
        };
    }

    /** Bonne réponse lisible par l'élève (texte de l'option, « Vrai »/« Faux », ou première réponse acceptée). */
    public static String correctAnswerLabel(SessionQuestion question) {
        return switch (question.getType()) {
            case MULTIPLE_CHOICE -> question.getOptions().stream()
                    .filter(o -> o.getKey().equalsIgnoreCase(question.getCorrectOption()))
                    .map(SessionOption::getText)
                    .findFirst()
                    .orElse(question.getCorrectOption());
            case TRUE_FALSE -> Boolean.TRUE.equals(toBoolean(question.getCorrectOption())) ? "Vrai" : "Faux";
            case SHORT_ANSWER -> question.getAcceptedAnswers().isEmpty() ? null : question.getAcceptedAnswers().getFirst();
        };
    }

    /** {@code true} / {@code false} / null si la saisie n'est ni vraie ni fausse. */
    public static Boolean toBoolean(String value) {
        if (value == null) {
            return null;
        }
        String word = normalize(value);
        if (TRUE_WORDS.contains(word)) {
            return true;
        }
        if (FALSE_WORDS.contains(word)) {
            return false;
        }
        return null;
    }

    /**
     * Normalisation tolérante aux variations de saisie : casse, accents, espaces, ponctuation finale,
     * exposants (² → ^2) et tirets typographiques.
     */
    public static String normalize(String value) {
        String text = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace("²", "^2")
                .replace("³", "^3")
                .replaceAll("[−–—]", "-")
                .replace('’', '\'')
                .replaceAll("\\s+", "");
        return text.replaceAll("[.!?]+$", "");
    }

    public static boolean isOpenQuestion(QuestionType type) {
        return type == QuestionType.SHORT_ANSWER;
    }
}
