package com.platform.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PromotionAndProfileTest extends AbstractIntegrationTest {

    private static final List<List<List<Double>>> PONTEVEDRA_ZONE = List.of(List.of(
            List.of(-8.80, 42.30),
            List.of(-8.40, 42.30),
            List.of(-8.40, 42.60),
            List.of(-8.80, 42.60),
            List.of(-8.80, 42.30)
    ));

    private static final byte[] PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D,
            0x49, 0x48, 0x44, 0x52, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00, 0x00, 0x01, 0x08, 0x02,
            0x00, 0x00, 0x00, (byte) 0x90, 0x77, 0x53, (byte) 0xDE, 0x00, 0x00, 0x00, 0x0C,
            0x49, 0x44, 0x41, 0x54, 0x08, (byte) 0xD7, 0x63, (byte) 0xF8, (byte) 0xCF, (byte) 0xC0,
            0x00, 0x00, 0x00, 0x03, 0x00, 0x01, 0x00, 0x05, (byte) 0xFE, 0x02, (byte) 0xFE, 0x00,
            0x00, 0x00, 0x00, 0x49, 0x45, 0x4E, 0x44, (byte) 0xAE, 0x42, 0x60, (byte) 0x82
    };

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    UserRepository userRepository;
    @Autowired
    PasswordEncoder passwordEncoder;

    @Test
    void hosteleroSeesPaidShowcaseWithoutConnectingAndCanRequestInterest() throws Exception {
        String hosteleroToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("vitrinah"), Role.HOSTELER);
        JsonNode catalog = getJson(hosteleroToken, "/api/v1/catalog/categories");
        JsonNode types = getJson(hosteleroToken, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String restaurante = idByCode(types, "RESTAURANTE");
        upsertHostelry(hosteleroToken, restaurante);

        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + hosteleroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", "Restaurante Barria",
                                "establishmentTypeId", restaurante,
                                "latitude", 42.4317,
                                "longitude", -8.6446,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", "Ana",
                                "phone", "666111222",
                                "email", "contacto@barria.example",
                                "bio", "Cocina gallega de mercado"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Cocina gallega de mercado"));

        mockMvc.perform(multipart("/api/v1/hostelries/me/avatar")
                        .file(new MockMultipartFile("file", "avatar.png", "image/png", PNG))
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasAvatar").value(true));

        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("vitrinad"), Role.DISTRIBUTOR);
        String distributorId = upsertDistributor(distributorToken, List.of(bebidas), List.of(restaurante));
        createCoverage(distributorToken, "Zona Pontevedra", PONTEVEDRA_ZONE, List.of(bebidas));

        mockMvc.perform(get("/api/v1/credits")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adCost").value(10));

        mockMvc.perform(multipart("/api/v1/distributor/promotions")
                        .file(new MockMultipartFile("file", "ad.png", "image/png", PNG))
                        .param("headline", "Cerveza de temporada")
                        .param("body", "Nueva referencia gallega para terraza")
                        .param("categoryId", bebidas)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_CREDITS"));

        String adminToken = createAdminAndLogin();
        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "distributorId", distributorId,
                                "amount", 20,
                                "reason", "Test ads"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(20));

        MvcResult published = mockMvc.perform(multipart("/api/v1/distributor/promotions")
                        .file(new MockMultipartFile("file", "ad.png", "image/png", PNG))
                        .param("headline", "Cerveza de temporada")
                        .param("body", "Nueva referencia gallega para terraza")
                        .param("categoryId", bebidas)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headline").value("Cerveza de temporada"))
                .andExpect(jsonPath("$.live").value(true))
                .andReturn();
        String promotionId = objectMapper.readTree(published.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/credits")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(jsonPath("$.balance").value(10))
                .andExpect(jsonPath("$.unlockCost").value(0))
                .andExpect(jsonPath("$.featuredUnlocksFree").value(true))
                .andExpect(jsonPath("$.adDurationDays").value(7));

        JsonNode feedItem = findById(getJson(hosteleroToken, "/api/v1/hostelries/me/promotions"), promotionId);
        // Not connected yet: the ad shows what is on offer, not who offers it.
        assertThat(feedItem.get("companyName").asText()).startsWith("Distribuidor de ").doesNotContain("Atlantico");
        assertThat(feedItem.get("headline").asText()).isEqualTo("Cerveza de temporada");
        assertThat(feedItem.has("phone")).isFalse();
        assertThat(feedItem.has("email")).isFalse();
        assertThat(feedItem.get("canRequestInterest").asBoolean()).isFalse();
        assertThat(feedItem.get("matchId").isNull()).isTrue();

        mockMvc.perform(get("/api/v1/hostelries/me/promotions/" + promotionId + "/image")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk());

        createAndActivateNeed(hosteleroToken, bebidas);
        JsonNode afterNeed = findById(getJson(hosteleroToken, "/api/v1/hostelries/me/promotions"), promotionId);
        assertThat(afterNeed.get("canRequestInterest").asBoolean()).isTrue();
        String matchId = afterNeed.get("matchId").asText();

        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + matchId + "/interest")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interested").value(true))
                .andExpect(jsonPath("$.distributor.phone").doesNotExist());

        JsonNode opportunity = getJson(distributorToken, "/api/v1/distributor/opportunities/" + matchId);
        assertThat(opportunity.get("showcase").get("bio").asText()).isEqualTo("Cocina gallega de mercado");
        assertThat(opportunity.get("showcase").get("hasAvatar").asBoolean()).isTrue();
        assertThat(opportunity.get("tradeName")).isNull();
        assertThat(opportunity.get("contact")).isNull();

        mockMvc.perform(get("/api/v1/distributor/opportunities/" + matchId + "/media/avatar")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/" + matchId + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contact.phone").value("666111222"));

        mockMvc.perform(get("/api/v1/credits")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(jsonPath("$.balance").value(10))
                .andExpect(jsonPath("$.featuredUnlocksFree").value(true));

        mockMvc.perform(get("/api/v1/hostelries/me/matches/" + matchId)
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionAccepted").value(true))
                .andExpect(jsonPath("$.distributor.phone").value("986000111"));
    }

    private void upsertHostelry(String token, String typeId) throws Exception {
        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", "Restaurante Barria",
                                "establishmentTypeId", typeId,
                                "latitude", 42.4317,
                                "longitude", -8.6446,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", "Ana",
                                "phone", "666111222",
                                "email", "contacto@barria.example"
                        ))))
                .andExpect(status().isOk());
    }

    private void createAndActivateNeed(String token, String categoryId) throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/needs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "categoryId", categoryId,
                                "title", "Busco proveedor de bebidas"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String needId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/v1/needs/" + needId + "/activate")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    private String upsertDistributor(String token, List<String> categoryIds, List<String> typeIds) throws Exception {
        MvcResult result = mockMvc.perform(put("/api/v1/distributors/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyName", "Distribuciones Atlantico",
                                "contactName", "Luis",
                                "phone", "986000111",
                                "email", "ventas@atlantico.example",
                                "city", "Vigo",
                                "province", "Pontevedra",
                                "acceptingOpportunities", true,
                                "commercialDescription", "Bebidas para hosteleria en Galicia",
                                "categoryIds", categoryIds,
                                "establishmentTypeIds", typeIds
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private void createCoverage(String token, String name, List<List<List<Double>>> polygon, List<String> categoryIds) throws Exception {
        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "polygon", Map.of("type", "Polygon", "coordinates", polygon),
                                "categoryIds", categoryIds
                        ))))
                .andExpect(status().isCreated());
    }

    private String createAdminAndLogin() throws Exception {
        String email = AuthSupport.uniqueEmail("admin");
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
        return objectMapper.readTree(login.getResponse().getContentAsString()).get("token").asText();
    }

    private JsonNode getJson(String token, String path) throws Exception {
        MvcResult result = mockMvc.perform(get(path).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private JsonNode findById(JsonNode array, String id) {
        for (JsonNode node : array) {
            if (id.equals(node.get("id").asText())) {
                return node;
            }
        }
        throw new AssertionError("Promotion " + id + " not in feed");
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
