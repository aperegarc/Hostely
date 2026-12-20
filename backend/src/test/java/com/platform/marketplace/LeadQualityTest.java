package com.platform.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.HashMap;
import java.util.List;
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
@TestPropertySource(properties = {
        "app.credits.welcome=2",
        "app.leads.max-connections-per-hostelry=1"
})
class LeadQualityTest extends AbstractIntegrationTest {

    private static final List<List<List<Double>>> PONTEVEDRA_ZONE = List.of(List.of(
            List.of(-8.80, 42.30),
            List.of(-8.40, 42.30),
            List.of(-8.40, 42.60),
            List.of(-8.80, 42.60),
            List.of(-8.80, 42.30)
    ));

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @MockitoBean
    JavaMailSender mailSender;

    @BeforeEach
    void stubMailSender() {
        JavaMailSenderImpl real = new JavaMailSenderImpl();
        when(mailSender.createMimeMessage()).thenAnswer((invocation) -> real.createMimeMessage());
        doNothing().when(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void qualifiedNeedConnectionCapWelcomeCreditsAndOutcome() throws Exception {
        String hostelero = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("hq"), Role.HOSTELER);
        String bebidas = idByCode(getJson(hostelero, "/api/v1/catalog/categories"), "BEBIDAS");
        String restaurante = idByCode(getJson(hostelero, "/api/v1/catalog/establishment-types"), "RESTAURANTE");
        upsertHostelry(hostelero, restaurante);

        String first = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("dq1"), Role.DISTRIBUTOR);
        String firstId = setUpDistributor(first, bebidas, restaurante);
        String second = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("dq2"), Role.DISTRIBUTOR);
        String secondId = setUpDistributor(second, bebidas, restaurante);

        mockMvc.perform(get("/api/v1/credits").header("Authorization", "Bearer " + first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(2));

        Map<String, Object> need = new HashMap<>();
        need.put("categoryId", bebidas);
        need.put("title", "Cerveza de barril");
        need.put("urgency", "NOW");
        need.put("monthlySpend", "OVER_3000");
        need.put("switchReason", "PRICE");
        MvcResult created = mockMvc.perform(post("/api/v1/needs")
                        .header("Authorization", "Bearer " + hostelero)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(need)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.urgency").value("NOW"))
                .andReturn();
        String needId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/v1/needs/" + needId + "/activate").header("Authorization", "Bearer " + hostelero))
                .andExpect(status().isOk());

        JsonNode matches = getJson(hostelero, "/api/v1/hostelries/me/matches");
        String firstMatch = matchFor(matches, firstId);
        String secondMatch = matchFor(matches, secondId);

        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + firstMatch + "/interest")
                        .header("Authorization", "Bearer " + hostelero))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + secondMatch + "/interest")
                        .header("Authorization", "Bearer " + hostelero))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTEREST_LIMIT_REACHED"));

        mockMvc.perform(get("/api/v1/distributor/opportunities/" + firstMatch)
                        .header("Authorization", "Bearer " + first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.otherProviders").value(0))
                .andExpect(jsonPath("$.needs[0].monthlySpend").value("OVER_3000"))
                .andExpect(jsonPath("$.needs[0].switchReason").value("PRICE"))
                .andExpect(jsonPath("$.outcome").doesNotExist());

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + firstMatch + "/outcome")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"WON\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/leads/" + firstMatch + "/unlock").header("Authorization", "Bearer " + first))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/credits").header("Authorization", "Bearer " + first))
                .andExpect(jsonPath("$.balance").value(1));

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + firstMatch + "/outcome")
                        .header("Authorization", "Bearer " + first)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"outcome\":\"WON\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("WON"));

        // The outcome survives the need being closed.
        mockMvc.perform(post("/api/v1/needs/" + needId + "/close").header("Authorization", "Bearer " + hostelero))
                .andExpect(status().isOk());
        assertThat(getJson(first, "/api/v1/distributor/opportunities/" + firstMatch).get("outcome").asText())
                .isEqualTo("WON");
    }

    /** Los negocios ficticios de la demo no se cruzan con los reales, llegue quien llegue primero. */
    @Test
    void demoBusinessesNeverMeetRealOnes() throws Exception {
        String hostelero = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("real"), Role.HOSTELER);
        String categoria = idByCode(getJson(hostelero, "/api/v1/catalog/categories"), "BEBIDAS");
        String tipo = idByCode(getJson(hostelero, "/api/v1/catalog/establishment-types"), "RESTAURANTE");
        upsertHostelry(hostelero, tipo);

        String demoBeforeId = setUpDistributor(demoDistributor(), categoria, tipo);
        String realId = setUpDistributor(AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("real-d"), Role.DISTRIBUTOR), categoria, tipo);

        MvcResult created = mockMvc.perform(post("/api/v1/needs")
                        .header("Authorization", "Bearer " + hostelero)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("categoryId", categoria, "title", "Refrescos"))))
                .andExpect(status().isCreated())
                .andReturn();
        String needId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/v1/needs/" + needId + "/activate").header("Authorization", "Bearer " + hostelero))
                .andExpect(status().isOk());

        // Distribuidor ficticio que define su zona cuando la necesidad real ya está publicada.
        String demoAfterId = setUpDistributor(demoDistributor(), categoria, tipo);

        List<String> seen = getJson(hostelero, "/api/v1/hostelries/me/matches").findValuesAsText("id");
        assertThat(seen).contains(realId).doesNotContain(demoBeforeId, demoAfterId);
    }

    private String demoDistributor() throws Exception {
        String email = AuthSupport.uniqueEmail("ficticio");
        String token = AuthSupport.registerAndToken(mockMvc, objectMapper, email, Role.DISTRIBUTOR);
        jdbcTemplate.update("UPDATE users SET demo = TRUE WHERE email = ?", email);
        return token;
    }

    private void upsertHostelry(String token, String typeId) throws Exception {
        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", "Taberna Calidade",
                                "establishmentTypeId", typeId,
                                "latitude", 42.4317,
                                "longitude", -8.6446,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", "Uxía",
                                "phone", "666333444",
                                "email", "uxia@calidade.example"
                        ))))
                .andExpect(status().isOk());
    }

    private String setUpDistributor(String token, String categoryId, String typeId) throws Exception {
        MvcResult result = mockMvc.perform(put("/api/v1/distributors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", "Bebidas Rías",
                                "contactName", "Brais",
                                "phone", "986000222",
                                "email", "ventas@rias.example",
                                "acceptingOpportunities", true,
                                "categoryIds", List.of(categoryId),
                                "establishmentTypeIds", List.of(typeId)
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Pontevedra",
                                "polygon", Map.of("type", "Polygon", "coordinates", PONTEVEDRA_ZONE),
                                "categoryIds", List.of(categoryId)
                        ))))
                .andExpect(status().isCreated());
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String matchFor(JsonNode matches, String distributorId) {
        for (JsonNode node : matches) {
            if (distributorId.equals(node.path("distributor").path("id").asText())) {
                return node.get("id").asText();
            }
        }
        throw new AssertionError("No match for distributor " + distributorId);
    }

    private JsonNode getJson(String token, String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String idByCode(JsonNode array, String code) {
        for (JsonNode node : array) {
            if (code.equals(node.get("code").asText())) {
                return node.get("id").asText();
            }
        }
        throw new IllegalStateException("Missing catalog code " + code);
    }
}
