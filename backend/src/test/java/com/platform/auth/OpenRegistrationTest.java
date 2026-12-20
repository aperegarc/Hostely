package com.platform.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.auth.dto.LoginRequest;
import com.platform.auth.dto.RegisterRequest;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Configuración de la versión publicada: perfil prod, altas abiertas y sin proveedor de correo (render.yaml). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("prod")
@TestPropertySource(properties = {
        "EMAIL_VERIFICATION_REQUIRED=false",
        "app.mail.enabled=false",
        "app.security.client-ip-header=X-Vercel-Forwarded-For",
        "JWT_SECRET=0123456789abcdef0123456789abcdef0123456789abcdef",
        "CORS_ALLOWED_ORIGINS=https://hostely.example",
        "APP_PUBLIC_URL=https://hostely.example",
        "MAIL_LOCAL_CAPTURE=false"
})
class OpenRegistrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;

    @Test
    void newBusinessRegistersAndLogsInWithoutEmail() throws Exception {
        for (Role role : new Role[]{Role.HOSTELER, Role.DISTRIBUTOR}) {
            String email = AuthSupport.uniqueEmail("nuevo");
            mockMvc.perform(post("/api/v1/auth/register")
                            .header("X-Vercel-Forwarded-For", "203.0.113.10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new RegisterRequest(email, "password1", role, true))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.user.status").value("ACTIVE"))
                    .andExpect(jsonPath("$.user.demo").value(false));
            mockMvc.perform(login(email, "password1", "203.0.113.10")).andExpect(status().isOk());
        }
    }

    @Test
    void passwordRecoveryDoesNotPromiseAnEmail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alguien@ejemplo.test\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("MAIL_DISABLED"));
    }

    @Test
    void oneVisitorHittingTheLoginLimitDoesNotBlockTheRest() throws Exception {
        for (int i = 0; i < 8; i++) {
            mockMvc.perform(login("nadie@ejemplo.test", "incorrecta", "203.0.113.20"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(login("nadie@ejemplo.test", "incorrecta", "203.0.113.20"))
                .andExpect(status().isTooManyRequests());
        mockMvc.perform(login("nadie@ejemplo.test", "incorrecta", "203.0.113.21"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void forgingTheVisitorAddressStillHitsTheProxyLimit() throws Exception {
        int last = 0;
        for (int i = 0; i < 81; i++) {
            last = mockMvc.perform(login("nadie@ejemplo.test", "incorrecta", "198.51.100." + i)
                            .header("X-Forwarded-For", "192.0.2.77"))
                    .andReturn().getResponse().getStatus();
        }
        org.assertj.core.api.Assertions.assertThat(last).isEqualTo(429);
    }

    @Test
    void sessionIsRequiredForPrivateData() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me")).andExpect(status().is4xxClientError());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(
            String email, String password, String visitor) throws Exception {
        return post("/api/v1/auth/login")
                .header("X-Vercel-Forwarded-For", visitor)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new LoginRequest(email, password)));
    }
}
