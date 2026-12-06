package com.akili.api.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConsentAndAccountIntegrationTest extends IntegrationTestSupport {

    private final JsonMapper json = JsonMapper.builder().build();

    private List<String> currentDocumentIds() throws Exception {
        String body = mvc.perform(get("/api/legal/documents")).andReturn().getResponse().getContentAsString();
        List<String> ids = new ArrayList<>();
        for (JsonNode node : json.readTree(body)) {
            ids.add(node.get("id").asString());
        }
        return ids;
    }

    @Test
    void consentsGivenAtSignupAreRecordedWithTheProfile() throws Exception {
        UUID id = UUID.randomUUID();
        List<String> docs = currentDocumentIds();
        mvc.perform(get("/api/profiles/me").with(student(id, Map.of("grade", "3e", "consent_document_ids", docs))))
                .andExpect(jsonPath("$.pendingConsents", hasSize(0)));
        mvc.perform(get("/api/consents/me").with(student(id)))
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].method").value("SIGNUP"));
    }

    @Test
    void newVersionOfADocumentMustBeAcceptedAgain() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(id, Map.of("grade", "3e", "consent_document_ids", currentDocumentIds()))));

        String version = "t" + UUID.randomUUID().toString().substring(0, 8);
        String published = mvc.perform(post("/api/admin/legal/documents").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\": \"PRIVACY\", \"version\": \"" + version + "\", \"title\": \"Confidentialité\", \"content\": \"Nouveau texte\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String newId = json.readTree(published).get("id").asString();

        mvc.perform(get("/api/profiles/me").with(student(id)))
                .andExpect(jsonPath("$.pendingConsents", hasSize(1)))
                .andExpect(jsonPath("$.pendingConsents[0].id").value(newId));
        mvc.perform(post("/api/consents").with(student(id)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"documentIds\": [\"" + newId + "\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].method").value("IN_APP"));
        mvc.perform(get("/api/profiles/me").with(student(id))).andExpect(jsonPath("$.pendingConsents", hasSize(0)));
    }

    @Test
    void onlyCurrentVersionsCanBeAccepted() throws Exception {
        mvc.perform(post("/api/consents").with(student(UUID.randomUUID())).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"documentIds\": [\"" + UUID.randomUUID() + "\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("document_not_current"));
    }

    @Test
    void legalDocumentTextIsPublic() throws Exception {
        String id = currentDocumentIds().getFirst();
        mvc.perform(get("/api/legal/documents/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isNotEmpty());
    }

    @Test
    void exportThenEraseBackendData() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(id, Map.of("first_name", "Zoé", "grade", "2nde"))));

        mvc.perform(get("/api/me/export").with(student(id)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"akili-mes-donnees.json\""))
                .andExpect(jsonPath("$.profile.firstName").value("Zoé"));

        mvc.perform(delete("/api/me/data").with(student(id))).andExpect(status().isNoContent());
        Integer remaining = jdbc.queryForObject("select count(*) from akili.student_profiles where user_id = ?", Integer.class, id);
        org.assertj.core.api.Assertions.assertThat(remaining).isZero();
    }
}
