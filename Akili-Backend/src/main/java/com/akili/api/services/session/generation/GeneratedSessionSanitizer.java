package com.akili.api.services.session.generation;

import com.akili.api.data.jpa.QuestionType;
import com.akili.api.data.jpa.SessionOption;
import com.akili.api.data.jpa.SessionQuestion;
import com.akili.api.services.session.AnswerChecker;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Validation stricte de ce que renvoie le modèle avant tout enregistrement : une question incohérente
 * (pas de bonne réponse, options dupliquées, type inconnu…) est écartée plutôt que de fausser les XP.
 * Le texte est aussi nettoyé de tout HTML (le contenu vient d'un LLM qui lit des documents arbitraires).
 */
public final class GeneratedSessionSanitizer {

    private static final String KEYS = "abcdef";

    private GeneratedSessionSanitizer() {
    }

    public record Result(String title, List<SessionQuestion> questions) {
    }

    public static Result sanitize(GeneratedSession raw, int questionCount, String fallbackTitle) {
        List<SessionQuestion> questions = new ArrayList<>();
        if (raw.questions() != null) {
            for (GeneratedSession.Question candidate : raw.questions()) {
                if (candidate == null || questions.size() >= questionCount) {
                    continue;
                }
                SessionQuestion question = toQuestion(candidate);
                if (question != null) {
                    questions.add(question);
                }
            }
        }
        int minimum = Math.max(1, (questionCount + 1) / 2);
        if (questions.size() < minimum) {
            throw GeneratedSessionParser.invalid(questions.size() + " valid questions out of " + questionCount + " requested");
        }
        String title = clean(raw.title(), 200);
        return new Result(title == null ? clean(fallbackTitle, 200) : title, questions);
    }

    private static SessionQuestion toQuestion(GeneratedSession.Question raw) {
        QuestionType type = parseType(raw.type());
        String prompt = clean(raw.prompt(), 2000);
        if (type == null || prompt == null) {
            return null;
        }
        SessionQuestion question = new SessionQuestion();
        question.setType(type);
        question.setPrompt(prompt);
        question.setHint(clean(raw.hint(), 1000));
        question.setExplanation(clean(raw.explanation(), 2000));
        question.setPoints(1);

        boolean valid = switch (type) {
            case MULTIPLE_CHOICE -> fillMultipleChoice(question, raw);
            case TRUE_FALSE -> fillTrueFalse(question, raw);
            case SHORT_ANSWER -> fillShortAnswer(question, raw);
        };
        return valid ? question : null;
    }

    private static boolean fillMultipleChoice(SessionQuestion question, GeneratedSession.Question raw) {
        if (raw.options() == null) {
            return false;
        }
        List<SessionOption> options = new ArrayList<>();
        Set<String> seenTexts = new LinkedHashSet<>();
        String correctKey = null;
        String expected = raw.correctOption() == null ? null : raw.correctOption().trim();
        for (GeneratedSession.Option option : raw.options()) {
            String text = option == null ? null : clean(option.text(), 500);
            if (text == null || !seenTexts.add(AnswerChecker.normalize(text)) || options.size() >= KEYS.length()) {
                continue;
            }
            String key = String.valueOf(KEYS.charAt(options.size()));
            options.add(new SessionOption(key, text));
            if (expected != null && (expected.equalsIgnoreCase(option.key()) || expected.equalsIgnoreCase(text))) {
                correctKey = key;
            }
        }
        if (options.size() < 2 || correctKey == null) {
            return false;
        }
        question.setOptions(options);
        question.setCorrectOption(correctKey);
        return true;
    }

    private static boolean fillTrueFalse(SessionQuestion question, GeneratedSession.Question raw) {
        Boolean value = AnswerChecker.toBoolean(raw.correctOption());
        if (value == null && raw.acceptedAnswers() != null && !raw.acceptedAnswers().isEmpty()) {
            value = AnswerChecker.toBoolean(raw.acceptedAnswers().getFirst());
        }
        if (value == null) {
            return false;
        }
        question.setCorrectOption(value.toString());
        return true;
    }

    private static boolean fillShortAnswer(SessionQuestion question, GeneratedSession.Question raw) {
        if (raw.acceptedAnswers() == null) {
            return false;
        }
        Set<String> normalized = new LinkedHashSet<>();
        List<String> answers = raw.acceptedAnswers().stream()
                .map(a -> clean(a, 300))
                .filter(Objects::nonNull)
                .filter(a -> normalized.add(AnswerChecker.normalize(a)))
                .limit(10)
                .toList();
        if (answers.isEmpty()) {
            return false;
        }
        question.setAcceptedAnswers(new ArrayList<>(answers));
        return true;
    }

    private static QuestionType parseType(String type) {
        if (type == null) {
            return null;
        }
        return switch (type.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_')) {
            case "MULTIPLE_CHOICE", "MCQ", "QCM" -> QuestionType.MULTIPLE_CHOICE;
            case "TRUE_FALSE", "VRAI_FAUX", "BOOLEAN" -> QuestionType.TRUE_FALSE;
            case "SHORT_ANSWER", "OPEN", "OPEN_ANSWER", "QUESTION_OUVERTE" -> QuestionType.SHORT_ANSWER;
            default -> null;
        };
    }

    /** Supprime le HTML, normalise les espaces, coupe à la longueur de la colonne ; null si vide. */
    static String clean(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String text = value.replaceAll("<[^>]*>", "").replaceAll("[\\t\\x0B\\f\\r ]+", " ").strip();
        if (text.isEmpty()) {
            return null;
        }
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
