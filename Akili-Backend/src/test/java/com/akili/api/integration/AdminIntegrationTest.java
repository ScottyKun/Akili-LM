package com.akili.api.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** L'administrateur est un gestionnaire : pas d'espace élève, mais la vue sur les élèves inscrits. */
class AdminIntegrationTest extends IntegrationTestSupport {

    @Test
    void adminHasNoStudentProfile() throws Exception {
        mvc.perform(get("/api/profiles/me").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admin").value(true))
                .andExpect(jsonPath("$.onboardingRequired").value(false))
                .andExpect(jsonPath("$.pendingConsents", hasSize(0)));
        mvc.perform(patch("/api/profiles/me").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"firstName\": \"X\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/sessions").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"notebookId\": \"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isForbidden());
        Integer profiles = jdbc.queryForObject("select count(*) from akili.student_profiles", Integer.class);
        org.assertj.core.api.Assertions.assertThat(profiles).isZero();
    }

    @Test
    void adminSeesRegisteredStudentsAndStats() throws Exception {
        UUID ines = UUID.randomUUID();
        UUID leo = UUID.randomUUID();
        mvc.perform(get("/api/profiles/me").with(student(ines, Map.of("first_name", "Inès", "grade", "3e"))));
        mvc.perform(get("/api/profiles/me").with(student(leo, Map.of("first_name", "Léo", "grade", "terminale"))));
        mvc.perform(post("/api/admin/gamification/xp-adjustments").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\": \"" + ines + "\", \"amount\": 300, \"note\": \"test\"}"));

        mvc.perform(get("/api/admin/students").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].email", hasItem(emailOf(ines))));
        mvc.perform(get("/api/admin/students").param("search", "inès").with(admin()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].grade.code").value("3e"))
                .andExpect(jsonPath("$[0].totalXp").value(300))
                .andExpect(jsonPath("$[0].level").value(3));
        mvc.perform(get("/api/admin/students").param("grade", "Terminale").with(admin()))
                .andExpect(jsonPath("$[0].firstName").value("Léo"));
        mvc.perform(get("/api/admin/students/" + ines).with(admin()))
                .andExpect(jsonPath("$.student.firstName").value("Inès"))
                .andExpect(jsonPath("$.progress.summary.totalXp").value(300))
                .andExpect(jsonPath("$.subjects[*].code", hasItem("francais")));
        mvc.perform(get("/api/admin/stats").with(admin()))
                .andExpect(jsonPath("$.students").value(2))
                .andExpect(jsonPath("$.studentsByGrade[0].gradeLabel").value("3e"));
    }

    @Test
    void studentsCannotSeeTheStudentList() throws Exception {
        mvc.perform(get("/api/admin/students").with(student(UUID.randomUUID()))).andExpect(status().isForbidden());
    }
}
