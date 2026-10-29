package com.platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LaunchImprovementsTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    UserRepository userRepository;
    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    JavaMailSender mailSender;

    @BeforeEach
    void stubMail() throws Exception {
        JavaMailSenderImpl impl = new JavaMailSenderImpl();
        MimeMessage message = impl.createMimeMessage();
        when(mailSender.createMimeMessage()).thenReturn(message);
        doNothing().when(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void checkoutWithoutStripeKeyIsUnprocessable() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("pay"), Role.DISTRIBUTOR);
        JsonNode packs = getJson(token, "/api/v1/credits/packages");
        assertThat(packs.isArray()).isTrue();
        assertThat(packs.size()).isGreaterThan(0);
        assertThat(packs.get(0).get("priceCents").asInt()).isGreaterThan(0);

        mockMvc.perform(post("/api/v1/credits/checkout")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "packageId", packs.get(0).get("id").asText()
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("STRIPE_NOT_CONFIGURED"));
    }

    @Test
    void hosteleroCanInviteADistributor() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("host-inv"), Role.HOSTELER);
        JsonNode types = getJson(token, "/api/v1/catalog/establishment-types");
        String typeId = idByCode(types, "RESTAURANTE");
        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", "O Bar de Ana",
                                "establishmentTypeId", typeId,
                                "latitude", 42.4317,
                                "longitude", -8.6446,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", "Ana",
                                "phone", "666111222",
                                "email", "ana@obar.example"
                        ))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/hostelries/me/invites")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "proveedor@example.com"
                        ))))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminFunnelReturnsCounts() throws Exception {
        String email = AuthSupport.uniqueEmail("admin-funnel");
        User admin = new User();
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode("password1"));
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin.setGdprConsentAt(Instant.now());
        userRepository.save(admin);
        MvcResult login = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "password1"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/v1/admin/funnel").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registered").exists())
                .andExpect(jsonPath("$.unlocks").exists())
                .andExpect(jsonPath("$.purchases").exists())
                .andExpect(jsonPath("$.invites").exists());
    }

    private JsonNode getJson(String token, String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String idByCode(JsonNode array, String code) {
        for (JsonNode node : array) {
            if (code.equals(node.path("code").asText())) {
                return node.get("id").asText();
            }
        }
        throw new AssertionError("Missing catalog code " + code);
    }
}
