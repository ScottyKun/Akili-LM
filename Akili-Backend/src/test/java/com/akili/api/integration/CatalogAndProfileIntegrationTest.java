package com.akili.api.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CatalogAndProfileIntegrationTest extends IntegrationTestSupport {

    @Test
    void catalogIsPublicAndSeeded() throws Exception {
        mvc.perform(get("/api/catalog"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grades[*].code", contains("6e", "5e", "4e", "3e", "2nde", "1re", "Terminale")))
                .andExpect(jsonPath("$.grades[0].label").doesNotExist())
                .andExpect(jsonPath("$.grades[0].cycleLabel").doesNotExist())
                .andExpect(jsonPath("$.grades[?(@.code == '6e')].subjects[*].subjectCode", not(hasItem("lv2"))))
                .andExpect(jsonPath("$.grades[?(@.code == '1re')].subjects[?(@.subjectCode == 'nsi')].defaultSelected").value(false));
    }

    @Test
    void profileIsBootstrappedFromSignupMetadata() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(id, Map.of("first_name", "Inès", "grade", "terminale"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Inès"))
                .andExpect(jsonPath("$.grade.code").value("Terminale"))
                .andExpect(jsonPath("$.onboardingRequired").value(false))
                .andExpect(jsonPath("$.admin").value(false))
                // tronc commun coché, spécialités non
                .andExpect(jsonPath("$.subjects[*].code", hasItem("philosophie")))
                .andExpect(jsonPath("$.subjects[*].code", not(hasItem("nsi"))))
                // aucun accord transmis : les 3 documents sont à accepter
                .andExpect(jsonPath("$.pendingConsents", hasSize(3)));
    }

    @Test
    void accountWithoutGradeNeedsOnboarding() throws Exception {
        mvc.perform(get("/api/profiles/me").with(student(UUID.randomUUID(), Map.of())))
                .andExpect(jsonPath("$.onboardingRequired").value(true))
                .andExpect(jsonPath("$.subjects", hasSize(0)));
    }

    @Test
    void studentChoosesSubjectsAmongThoseOfHisGrade() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(patch("/api/profiles/me").with(student(id, Map.of("grade", "1re")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectCodes\": [\"francais\", \"nsi\", \"mathematiques\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjects[*].code", contains("francais", "mathematiques", "nsi")));

        mvc.perform(patch("/api/profiles/me").with(student(id, Map.of("grade", "1re")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjectCodes\": [\"technologie\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("invalid_subject"));
    }

    @Test
    void changingGradeResetsSubjectsToTheNewDefaults() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(patch("/api/profiles/me").with(student(id, Map.of("grade", "6e")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"gradeCode\": \"5e\", \"firstName\": \"  Léo \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Léo"))
                .andExpect(jsonPath("$.grade.code").value("5e"))
                .andExpect(jsonPath("$.subjects[*].code", hasItem("lv2")));
    }

    @Test
    void adminRoutesRequireTheAdminRole() throws Exception {
        mvc.perform(get("/api/admin/catalog").with(student(UUID.randomUUID()))).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/catalog").with(admin())).andExpect(status().isOk());
    }

    @Test
    void adminManagesGradesSubjectsAndCurriculum() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        String label = "Latin " + suffix;
        String grade = "CAP " + suffix;
        String code = "latin-" + suffix;
        mvc.perform(post("/api/admin/catalog/subjects").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"" + label + "\", \"icon\": \"scroll\", \"color\": \"#aa5500\", \"sortOrder\": 500}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.color").value("#AA5500"));
        // libellé déjà pris, quelle que soit la casse
        mvc.perform(post("/api/admin/catalog/subjects").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"" + label.toUpperCase() + "\", \"icon\": \"scroll\", \"color\": \"#aa5500\", \"sortOrder\": 501}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("subject_exists"));

        mvc.perform(post("/api/admin/catalog/grades").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"" + grade + "\", \"sortOrder\": 900}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(grade));
        mvc.perform(put("/api/admin/catalog/grades/" + grade + "/subjects").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subjects\": [{\"subjectCode\": \"" + code + "\", \"defaultSelected\": true},"
                                + " {\"subjectCode\": \"francais\", \"defaultSelected\": false}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjects[*].subjectCode", contains(code, "francais")));

        // un élève de cette classe suit la nouvelle matière : elle ne peut plus être supprimée, seulement désactivée
        UUID student = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(student, Map.of("grade", grade))))
                .andExpect(jsonPath("$.subjects[*].code", contains(code)));
        mvc.perform(delete("/api/admin/catalog/subjects/" + code).with(admin()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("subject_in_use"));

        // renommer la classe : le programme et l'élève suivent
        String renamed = "CAP pro " + suffix;
        mvc.perform(put("/api/admin/catalog/grades/" + grade).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"" + renamed + "\", \"sortOrder\": 900, \"active\": false}"))
                .andExpect(jsonPath("$.code").value(renamed))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.subjects[*].subjectCode", contains(code, "francais")));
        mvc.perform(get("/api/profiles/me").with(student(student, Map.of())))
                .andExpect(jsonPath("$.grade.code").value(renamed));
        mvc.perform(get("/api/catalog")).andExpect(jsonPath("$.grades[*].code", not(hasItem(renamed))));

        // « 6E » existe déjà sous la forme « 6e »
        mvc.perform(post("/api/admin/catalog/grades").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"6E\", \"sortOrder\": 1}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("grade_exists"));
    }

    @Test
    void adminReordersSubjectsAndGrades() throws Exception {
        String body = mvc.perform(get("/api/admin/catalog").with(admin())).andReturn().getResponse().getContentAsString();
        java.util.List<String> subjects = com.jayway.jsonpath.JsonPath.read(body, "$.subjects[*].code");
        java.util.List<String> grades = com.jayway.jsonpath.JsonPath.read(body, "$.grades[*].code");
        java.util.Collections.reverse(subjects);
        java.util.Collections.reverse(grades);

        mvc.perform(put("/api/admin/catalog/subjects/order").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(codes(subjects)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjects[0].code").value(subjects.getFirst()))
                .andExpect(jsonPath("$.subjects[0].sortOrder").value(10));
        mvc.perform(put("/api/admin/catalog/grades/order").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(codes(grades)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grades[*].code", contains(grades.toArray(String[]::new))));
        // liste incomplète : refusée
        mvc.perform(put("/api/admin/catalog/grades/order").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content(codes(grades.subList(1, grades.size()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("order_mismatch"));

        // remise dans l'ordre d'origine pour les autres tests
        java.util.Collections.reverse(subjects);
        java.util.Collections.reverse(grades);
        mvc.perform(put("/api/admin/catalog/subjects/order").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(codes(subjects))).andExpect(status().isOk());
        mvc.perform(put("/api/admin/catalog/grades/order").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content(codes(grades))).andExpect(status().isOk());
    }

    private static String codes(java.util.List<String> codes) {
        return "{\"codes\": [" + String.join(",", codes.stream().map(c -> "\"" + c + "\"").toList()) + "]}";
    }

    @Test
    void anEmailBelongsToASingleStudentProfile() throws Exception {
        UUID oldAccount = UUID.randomUUID();
        UUID newAccount = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(oldAccount, "famille@example.com", Map.of("grade", "4e"))))
                .andExpect(status().isOk());
        // compte Supabase supprimé puis recréé avec le même email
        mvc.perform(get("/api/profiles/me").with(student(newAccount, "Famille@example.com", Map.of("grade", "4e"))))
                .andExpect(status().isOk());

        mvc.perform(get("/api/admin/students/" + newAccount).with(admin()))
                .andExpect(jsonPath("$.student.email").value("Famille@example.com"));
        mvc.perform(get("/api/admin/students/" + oldAccount).with(admin()))
                .andExpect(jsonPath("$.student.email").doesNotExist());
    }

    @Test
    void invalidSubjectPayloadReturnsFieldErrors() throws Exception {
        mvc.perform(post("/api/admin/catalog/subjects").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"label\": \"\", \"icon\": \"x\", \"color\": \"rouge\", \"sortOrder\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("validation_failed"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("color")));
    }

    @Test
    void unauthenticatedProfileIsRejected() throws Exception {
        mvc.perform(get("/api/profiles/me")).andExpect(status().isUnauthorized());
    }

    static List<String> ids(String... values) {
        return List.of(values);
    }
}
