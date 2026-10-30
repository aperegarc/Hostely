package com.platform.leads.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DistributorPublicResponseTest {

    @Test
    void hidesTheCompanyNameAndItsDistinctiveWordsFromFreeText() {
        String text = "En Distribuciones Atlántico repartimos a diario. Atlántico, tu proveedor de bebidas en Galicia.";
        assertThat(DistributorPublicResponse.hideName(text, "Distribuciones Atlántico"))
                .isEqualTo("En [nombre oculto] repartimos a diario. [nombre oculto], tu proveedor de bebidas en Galicia.");
    }

    @Test
    void keepsGenericWordsAndHandlesMissingText() {
        assertThat(DistributorPublicResponse.hideName("Bebidas para hostelería en Galicia", "Bebidas Galicia"))
                .isEqualTo("Bebidas para hostelería en Galicia");
        assertThat(DistributorPublicResponse.hideName(null, "Atlántico")).isNull();
    }
}
