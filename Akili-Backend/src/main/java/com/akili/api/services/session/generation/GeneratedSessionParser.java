package com.akili.api.services.session.generation;

import com.akili.api.exception.ApiException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lecture tolérante de la sortie d'un modèle. Accepte :
 * <ul>
 *   <li>les blocs ```json et le texte parasite autour du JSON ;</li>
 *   <li>un tableau de questions à la racine, ou un objet qui enveloppe la séance ({@code {"session": {...}}}) ;</li>
 *   <li>une clé de questions renommée ({@code quiz}, {@code exercices}…) ;</li>
 *   <li>des options en simples chaînes ({@code ["Paris", "Lyon"]}) ou en objet ({@code {"a": "Paris"}}).</li>
 * </ul>
 * Les petits modèles locaux (qwen2.5:7b…) dérivent souvent du format demandé, surtout quand le contexte est tronqué.
 */
@Slf4j
public final class GeneratedSessionParser {

    private static final List<String> QUESTION_KEYS = List.of(
            "questions", "questions_list", "questionList", "items", "quiz", "exercices", "exercises", "qcm");
    private static final Set<String> QUESTION_FIELDS = Set.of(
            "prompt", "question", "enonce", "énoncé", "statement", "type");
    private static final String KEYS = "abcdef";
    private static final int PREVIEW_CHARS = 600;

    private GeneratedSessionParser() {
    }

    public static GeneratedSession parse(JsonMapper jsonMapper, String raw) {
        if (raw == null || raw.isBlank()) {
            throw invalid("empty response");
        }
        String json = extractJson(raw);
        if (json == null) {
            throw invalid("no JSON in response", raw);
        }
        try {
            JsonNode root = jsonMapper.readTree(json);
            ArrayNode questions = findQuestions(root, 0);
            if (questions == null) {
                throw invalid("no questions field", raw);
            }
            ObjectNode session = jsonMapper.createObjectNode();
            String title = findTitle(root, 0);
            if (title != null) {
                session.put("title", title);
            }
            ArrayNode normalized = session.putArray("questions");
            for (JsonNode question : questions) {
                if (question != null && question.isObject()) {
                    normalized.add(normalizeQuestion((ObjectNode) question.deepCopy()));
                }
            }
            return jsonMapper.treeToValue(session, GeneratedSession.class);
        } catch (JacksonException e) {
            throw invalid(e.getOriginalMessage(), raw);
        }
    }

    /** Du premier '{' ou '[' jusqu'au dernier délimiteur fermant correspondant. */
    private static String extractJson(String raw) {
        int object = raw.indexOf('{');
        int array = raw.indexOf('[');
        boolean arrayFirst = array >= 0 && (object < 0 || array < object);
        int start = arrayFirst ? array : object;
        int end = arrayFirst ? raw.lastIndexOf(']') : raw.lastIndexOf('}');
        return start < 0 || end <= start ? null : raw.substring(start, end + 1);
    }

    private static ArrayNode findQuestions(JsonNode node, int depth) {
        if (node == null || depth > 3) {
            return null;
        }
        if (node.isArray()) {
            return looksLikeQuestions(node) ? (ArrayNode) node : null;
        }
        if (!node.isObject()) {
            return null;
        }
        for (String key : QUESTION_KEYS) {
            JsonNode value = node.get(key);
            if (value != null && value.isArray()) {
                return (ArrayNode) value;
            }
        }
        // Un seul objet question à la racine : on l'accepte comme séance d'une question.
        if (depth == 0 && isQuestion(node)) {
            ArrayNode single = ((ObjectNode) node).arrayNode();
            single.add(node);
            return single;
        }
        for (Map.Entry<String, JsonNode> entry : node.properties()) {
            ArrayNode found = findQuestions(entry.getValue(), depth + 1);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static boolean looksLikeQuestions(JsonNode array) {
        if (array.isEmpty()) {
            return false;
        }
        for (JsonNode element : array) {
            if (isQuestion(element)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isQuestion(JsonNode node) {
        if (node == null || !node.isObject()) {
            return false;
        }
        for (String field : QUESTION_FIELDS) {
            if (node.has(field) && !"type".equals(field)) {
                return true;
            }
        }
        return false;
    }

    private static String findTitle(JsonNode node, int depth) {
        if (node == null || !node.isObject() || depth > 2) {
            return null;
        }
        for (String key : List.of("title", "titre", "name", "nom")) {
            JsonNode value = node.get(key);
            if (value != null && value.isString() && !value.asString().isBlank()) {
                return value.asString();
            }
        }
        for (Map.Entry<String, JsonNode> entry : node.properties()) {
            if (entry.getValue().isObject()) {
                String title = findTitle(entry.getValue(), depth + 1);
                if (title != null) {
                    return title;
                }
            }
        }
        return null;
    }

    /** Remet au format attendu les variantes de forme (pas de contenu inventé : la validation reste dans le sanitizer). */
    private static ObjectNode normalizeQuestion(ObjectNode question) {
        for (String key : List.of("options", "choices", "choix", "propositions")) {
            JsonNode options = question.get(key);
            if (options != null) {
                question.set(key, normalizeOptions(question, options));
            }
        }
        for (String key : List.of("correctOption", "correct_option", "correctAnswer", "correct_answer", "answer",
                "reponse", "réponse", "bonne_reponse")) {
            JsonNode value = question.get(key);
            if (value != null && (value.isBoolean() || value.isNumber())) {
                question.put(key, value.asString());
            }
        }
        for (String key : List.of("acceptedAnswers", "accepted_answers", "answers", "reponses", "réponses", "reponses_acceptees")) {
            JsonNode value = question.get(key);
            if (value != null && !value.isArray() && value.isValueNode()) {
                question.putArray(key).add(value.asString());
            }
        }
        return question;
    }

    private static JsonNode normalizeOptions(ObjectNode question, JsonNode options) {
        ArrayNode result = question.arrayNode();
        if (options.isArray()) {
            for (JsonNode option : options) {
                if (option.isValueNode()) {
                    ObjectNode o = result.addObject();
                    o.put("key", String.valueOf(KEYS.charAt(Math.min(result.size() - 1, KEYS.length() - 1))));
                    o.put("text", option.asString());
                } else {
                    result.add(option);
                }
            }
        } else if (options.isObject()) {
            for (Map.Entry<String, JsonNode> entry : options.properties()) {
                ObjectNode o = result.addObject();
                o.put("key", entry.getKey());
                o.put("text", entry.getValue().asString());
            }
        } else {
            return options;
        }
        return result;
    }

    static ApiException invalid(String reason) {
        return invalid(reason, null);
    }

    static ApiException invalid(String reason, String raw) {
        if (raw == null) {
            log.warn("Generated session rejected: {}", reason);
        } else {
            String preview = raw.length() > PREVIEW_CHARS ? raw.substring(0, PREVIEW_CHARS) + "…" : raw;
            log.warn("Generated session rejected: {} — model output starts with: {}", reason, preview.replaceAll("\\s+", " "));
        }
        return new ApiException(HttpStatus.BAD_GATEWAY, "generation_invalid",
                "Les questions générées étaient inexploitables, réessaie dans un instant");
    }
}
