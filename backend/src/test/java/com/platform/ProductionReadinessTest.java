package com.platform;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProductionReadinessTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void healthEndpointIsPublicAndHidesDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void userFacingErrorsAreInSpanish() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nadie@hostely.test\",\"password\":\"incorrecta-123\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Email o contraseña incorrectos"));

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"no-existe\",\"password\":\"NuevaClave-2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El enlace no es válido o ha caducado. Pide uno nuevo."));
    }

    @Test
    void unknownRoutesAreNotFoundInsteadOfServerErrors() throws Exception {
        // Bots probando rutas no deben contar como errores del servidor ni disparar alertas.
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("ruta"), Role.HOSTELER);
        mockMvc.perform(get("/api/v1/no-existe").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
