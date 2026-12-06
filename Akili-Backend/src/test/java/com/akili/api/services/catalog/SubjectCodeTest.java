package com.akili.api.services.catalog;

import com.akili.api.services.CatalogService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SubjectCodeTest {

    @Test
    void codeIsDerivedFromTheLabel() {
        assertThat(CatalogService.slug("Physique-Chimie")).isEqualTo("physique-chimie");
        assertThat(CatalogService.slug("  Éducation musicale ")).isEqualTo("education-musicale");
        assertThat(CatalogService.slug("Histoire-Géo & EMC")).isEqualTo("histoire-geo-emc");
        assertThat(CatalogService.slug("!!!")).isEqualTo("matiere");
        assertThat(CatalogService.slug("a".repeat(60))).hasSize(40);
    }
}
