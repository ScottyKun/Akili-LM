package com.akili.api.services;

import com.akili.api.config.properties.N8nProperties;
import com.akili.api.data.facades.AdaptationFacade;
import com.akili.api.data.facades.RevisionSheetFacade;
import com.akili.api.data.jpa.StudentProfile;
import com.akili.api.exception.ApiException;
import com.akili.api.security.AuthenticatedUser;
import com.akili.api.services.dto.RevisionSheetDTO;
import com.akili.api.services.n8n.N8nWorkflowClient;
import com.akili.api.services.supabase.SupabaseDataClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Fiches de révision générées par le workflow n8n « AkiliLM - Fiches de revision ».
 * <ol>
 *   <li>le cours est lu avec le JWT de l'élève (RLS) : il ne peut demander une fiche que sur ses propres cours ;</li>
 *   <li>n8n lit les règles de l'élève ({@code akili.adaptation_context(…, 'sheet', …)}) : format carte mentale commun
 *       à tous + règles de son profil, puis renvoie la fiche en JSON ;</li>
 *   <li>le backend enregistre la fiche complète dans akili.revision_sheets, la signature dans generated_contents, et
 *       renvoie à l'élève une version sans « additions » (liste des ajouts, réservée à l'équipe).</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RevisionSheetService {

    private static final int MAX_TITLE = 200;

    private final ProfileService profileService;
    private final SupabaseDataClient supabase;
    private final N8nWorkflowClient n8n;
    private final N8nProperties properties;
    private final AdaptationFacade adaptationFacade;
    private final RevisionSheetFacade sheets;
    private final JsonMapper jsonMapper;

    public boolean available() {
        return n8n.isConfigured(properties.sheetWebhookUrl());
    }

    public Optional<RevisionSheetDTO> latest(AuthenticatedUser user, UUID notebookId) {
        StudentProfile student = profileService.requireStudent(user);
        supabase.findCourse(user.accessToken(), notebookId).orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        return sheets.latest(student.getUserId(), notebookId).map(this::toDto);
    }

    public RevisionSheetDTO generate(AuthenticatedUser user, UUID notebookId) {
        StudentProfile student = profileService.requireStudent(user);
        SupabaseDataClient.Course course = supabase.findCourse(user.accessToken(), notebookId)
                .orElseThrow(() -> ApiException.notFound("Cours introuvable"));
        if (supabase.findSources(user.accessToken(), course.id()).isEmpty()) {
            throw ApiException.conflict("course_not_ready",
                    "Ce cours n'a pas encore de contenu analysé : attends la fin de l'analyse du document, puis réessaie");
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("notebook_id", course.id().toString());
        payload.put("user_id", student.getUserId().toString());
        payload.put("notebook_title", course.title());
        payload.put("subject_code", course.subjectCode() == null ? "" : course.subjectCode());

        JsonNode response = n8n.post(properties.sheetWebhookUrl(), payload);
        JsonNode sheet = response.path("sheet");
        String title = sheet.path("title").asString("").strip();
        if (!sheet.isObject() || title.isEmpty() || !sheet.path("branches").isArray() || sheet.path("branches").isEmpty()) {
            log.warn("Revision sheet workflow answered without a usable sheet: {}", response);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "generation_failed", "La création de la fiche a échoué, réessaie dans un instant");
        }
        if (title.length() > MAX_TITLE) {
            title = title.substring(0, MAX_TITLE);
        }
        RevisionSheetFacade.SheetRow row = sheets.insert(student.getUserId(), course.id(), title, jsonMapper.writeValueAsString(sheet));
        adaptationFacade.recordGeneration(student.getUserId(), "SHEET", row.id().toString(),
                response.path("signature").asString(""), response.path("attempts").asInt(1));
        return toDto(row);
    }

    /** Version élève : sans la liste des ajouts (« additions ») ni aucune trace d'adaptation. */
    private RevisionSheetDTO toDto(RevisionSheetFacade.SheetRow row) {
        JsonNode content = jsonMapper.readTree(row.content());
        if (content instanceof ObjectNode object) {
            object.remove("additions");
            object.remove("methods_applied");
            object.remove("signature");
        }
        return new RevisionSheetDTO(row.id(), row.notebookId(), row.title(), content, row.createdAt());
    }
}
