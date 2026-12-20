package com.platform.auth;

import com.platform.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Con las altas cerradas (REGISTRATION_ENABLED=false) el API no admite cuentas nuevas, ni siquiera llamando al API. */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "app.security.registration-enabled=false")
class RegistrationClosedTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void registrationIsRejectedWhenClosed() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alguien@ejemplo.test\",\"password\":\"Clave-Segura-2026\","
                                + "\"role\":\"HOSTELER\",\"gdprConsent\":true}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("REGISTRATION_CLOSED"));
    }
}
