package com.akili.api.services;

import com.akili.api.config.properties.N8nProperties;
import com.akili.api.data.facades.AdaptationFacade;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.GenerateStudioQuizRequestDTO;
import com.akili.api.services.dto.GeneratedQuizDTO;
import com.akili.api.services.n8n.N8nWorkflowClient;
import com.akili.api.services.supabase.SupabaseDataClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Génération d'un quiz du Studio par le workflow n8n « AkiliLM - Quiz Generation ».
 * <ol>
 *   <li>le cours est lu avec le JWT de l'élève (RLS) : il ne peut demander un quiz que sur ses propres cours ;</li>
 *   <li>le backend appelle n8n avec le {@code user_id} tiré du JWT et la matière du cours ; n8n lit les règles
 *       d'adaptation de l'élève ({@code akili.adaptation_context}) et écrit le quiz dans public.quizzes ;</li>
 *   <li>la signature des skills renvoyée par n8n est gardée dans akili.generated_contents ; l'élève ne reçoit que
 *       l'identifiant du quiz.</li>
 * </ol>
 * Pas de transaction : l'appel à n8n dure jusqu'à quelques dizaines de secondes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StudioQuizGenerationService {

    private static final int DEFAULT_QUESTION_COUNT = 10;

    private final ProfileService profileService;
    private final SupabaseDataClient supabase;
    private final N8nWorkflowClient n8n;
    private final N8nProperties properties;
    private final AdaptationFacade adaptationFacade;

    public boolean available() {
        return n8n.isConfigured(properties.quizWebhookUrl());
    }

    public GeneratedQuizDTO generate(AuthenticatedUser user, GenerateStudioQuizRequestDTO request) {
        StudentProfile student = profileService.requireStudent(user);
        SupabaseDataClient.Course course = supabase.findCourse(user.accessToken(), request.notebookId())
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        if (supabase.findSources(user.accessToken(), course.id()).isEmpty()) {
            throw ApiException.conflict("course_not_ready",
                    "Ce cours n'a pas encore de contenu analysé : attends la fin de l'analyse du document, puis réessaie");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notebook_id", course.id().toString());
        payload.put("user_id", student.getUserId().toString());
        payload.put("num_questions", request.questionCount() == null ? DEFAULT_QUESTION_COUNT : request.questionCount());
        payload.put("notebook_title", course.title());
        payload.put("subject_code", course.subjectCode() == null ? "" : course.subjectCode());

        JsonNode response = n8n.post(properties.quizWebhookUrl(), payload);
        UUID quizId = uuid(response.path("quiz_id").asString(null));
        if (quizId == null) {
            log.warn("Quiz workflow answered without quiz_id: {}", response);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "generation_failed", "La génération du quiz a échoué, réessaie dans un instant");
        }
        int attempts = response.path("attempts").asInt(1);
        adaptationFacade.recordGeneration(student.getUserId(), "QUIZ", quizId.toString(),
                response.path("signature").asString(""), attempts);
        return new GeneratedQuizDTO(quizId, response.path("questions_created").asInt(0));
    }

    private static UUID uuid(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
