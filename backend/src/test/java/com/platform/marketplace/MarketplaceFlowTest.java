package com.platform.marketplace;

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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MarketplaceFlowTest extends AbstractIntegrationTest {

    private static final List<List<List<Double>>> PONTEVEDRA_ZONE = List.of(List.of(
            List.of(-8.80, 42.30),
            List.of(-8.40, 42.30),
            List.of(-8.40, 42.60),
            List.of(-8.80, 42.60),
            List.of(-8.80, 42.30)
    ));

    private static final List<List<List<Double>>> MADRID_ZONE = List.of(List.of(
            List.of(-3.90, 40.30),
            List.of(-3.50, 40.30),
            List.of(-3.50, 40.60),
            List.of(-3.90, 40.60),
            List.of(-3.90, 40.30)
    ));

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
    void stubMailSender() {
        JavaMailSenderImpl real = new JavaMailSenderImpl();
        when(mailSender.createMimeMessage()).thenAnswer((invocation) -> real.createMimeMessage());
        doNothing().when(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void matchingCreditsUnlockAndPrivacy() throws Exception {
        String hosteleroToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("h"), Role.HOSTELER);
        JsonNode catalog = getJson(hosteleroToken, "/api/v1/catalog/categories");
        JsonNode types = getJson(hosteleroToken, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String alimentacion = idByCode(catalog, "ALIMENTACION");
        String restaurante = idByCode(types, "RESTAURANTE");

        upsertHostelry(hosteleroToken, restaurante, 42.4317, -8.6446);
        String needId = createAndActivateNeed(hosteleroToken, bebidas);

        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("d"), Role.DISTRIBUTOR);
        String distributorId = upsertDistributor(distributorToken, List.of(bebidas, alimentacion), List.of(restaurante));
        MockMultipartFile catalogPdf = new MockMultipartFile(
                "file",
                "catalogo.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj<<>>endobj\n".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/distributors/me/catalog")
                        .file(catalogPdf)
                        .param("publicCatalog", "true")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.catalogAvailable").value(true))
                .andExpect(jsonPath("$.catalogPdfPublic").value(true));
        createCoverage(distributorToken, "Zona Pontevedra", PONTEVEDRA_ZONE, List.of(bebidas, alimentacion));
        String alimentacionNeedId = createAndActivateNeed(hosteleroToken, alimentacion);

        MvcResult hosteleroMatches = mockMvc.perform(get("/api/v1/hostelries/me/matches")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode grouped = findByDistributorId(
                objectMapper.readTree(hosteleroMatches.getResponse().getContentAsString()),
                distributorId
        );
        assertThat(grouped.get("needs").size()).isEqualTo(2);
        assertThat(grouped.get("interested").asBoolean()).isFalse();
        // Before the connection the distributor is anonymous: no name, contact or branded catalogue.
        assertThat(grouped.get("distributor").get("catalogAvailable").asBoolean()).isFalse();
        assertThat(grouped.get("distributor").has("companyName")).isFalse();
        assertThat(grouped.get("distributor").get("alias").asText()).startsWith("Distribuidor de ");
        assertThat(grouped.get("distributor").has("phone")).isFalse();
        assertThat(grouped.get("distributor").has("email")).isFalse();
        String matchId = grouped.get("id").asText();

        MvcResult opportunitiesResult = mockMvc.perform(get("/api/v1/distributor/opportunities")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andReturn();
        String body = opportunitiesResult.getResponse().getContentAsString();
        assertThat(body).doesNotContain("666111222");
        assertThat(body).doesNotContain("contacto@barria.example");
        JsonNode opportunity = findById(objectMapper.readTree(body), matchId);
        assertThat(opportunity.get("city").asText()).isEqualTo("Pontevedra");
        assertThat(opportunity.get("needs").size()).isEqualTo(2);
        assertThat(opportunity.has("contact")).isFalse();
        assertThat(opportunity.has("phone")).isFalse();
        assertThat(opportunity.has("email")).isFalse();
        assertThat(opportunity.has("tradeName")).isFalse();

        mockMvc.perform(get("/api/v1/distributors/" + distributorId + "/catalog")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/leads/" + matchId + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("HOSTELERO_NOT_INTERESTED"));

        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + matchId + "/interest")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INTERESTED"))
                .andExpect(jsonPath("$.interested").value(true))
                .andExpect(jsonPath("$.distributor.phone").doesNotExist());

        mockMvc.perform(get("/api/v1/distributor/opportunities/" + matchId)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hosteleroInterested").value(true))
                .andExpect(jsonPath("$.contact").doesNotExist())
                .andExpect(jsonPath("$.rating.count").value(0));

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/rating")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("score", 5))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CONNECTION_NOT_ACCEPTED"));

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/report")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "GHOST"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CONNECTION_NOT_ACCEPTED"));

        mockMvc.perform(post("/api/v1/leads/" + matchId + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_CREDITS"));

        String adminToken = createAdminAndLogin();
        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "distributorId", distributorId,
                                "amount", 10,
                                "reason", "test grant"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(10))
                .andExpect(jsonPath("$.unlockCost").value(1))
                .andExpect(jsonPath("$.featuredUnlocksFree").value(false));

        mockMvc.perform(post("/api/v1/leads/" + matchId + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contact.phone").value("666111222"))
                .andExpect(jsonPath("$.contact.email").value("contacto@barria.example"))
                .andExpect(jsonPath("$.contact.tradeName").value("Restaurante Barria"))
                .andExpect(jsonPath("$.tradeName").value("Restaurante Barria"));

        JsonNode unlockedList = getJson(distributorToken, "/api/v1/distributor/opportunities");
        assertThat(findById(unlockedList, matchId).path("tradeName").asText()).isEqualTo("Restaurante Barria");
        assertThat(findById(unlockedList, matchId).path("rating").path("count").asInt()).isZero();

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/rating")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("score", 5))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating.average").value(5.0))
                .andExpect(jsonPath("$.rating.count").value(1))
                .andExpect(jsonPath("$.myScore").value(5));

        mockMvc.perform(get("/api/v1/hostelries/me/matches/" + matchId)
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distributor.rating.count").value(0));

        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + matchId + "/rating")
                        .header("Authorization", "Bearer " + hosteleroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("score", 4))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.distributor.rating.average").value(4.0))
                .andExpect(jsonPath("$.distributor.rating.count").value(1))
                .andExpect(jsonPath("$.myScore").value(4));

        mockMvc.perform(post("/api/v1/leads/" + matchId + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contact.phone").value("666111222"));

        mockMvc.perform(get("/api/v1/hostelries/me/matches/" + matchId)
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionAccepted").value(true))
                .andExpect(jsonPath("$.distributor.phone").value("986000111"))
                .andExpect(jsonPath("$.distributor.email").value("ventas@atlantico.example"))
                .andExpect(jsonPath("$.distributor.companyName").value("Distribuciones Atlantico"))
                .andExpect(jsonPath("$.distributor.catalogAvailable").value(true));
        mockMvc.perform(get("/api/v1/distributors/" + distributorId + "/catalog")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/introduce")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONTACTED"))
                .andExpect(jsonPath("$.introductionSent").value(true))
                .andExpect(jsonPath("$.catalogAvailable").value(true))
                .andExpect(jsonPath("$.contact.email").value("contacto@barria.example"))
                .andExpect(jsonPath("$.mail.sentTo").value("contacto@barria.example"))
                .andExpect(jsonPath("$.mail.localCapture").value(true));
        verify(mailSender, org.mockito.Mockito.atLeastOnce()).send(any(MimeMessage.class));

        mockMvc.perform(get("/api/v1/credits/transactions")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("UNLOCK"))
                .andExpect(jsonPath("$[1].type").value("GRANT"));

        mockMvc.perform(get("/api/v1/credits")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(9));

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/report")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reason", "GHOST",
                                "details", "El local no existe en esa dirección"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.report.status").value("OPEN"))
                .andExpect(jsonPath("$.report.reason").value("GHOST"));

        mockMvc.perform(post("/api/v1/distributor/opportunities/" + matchId + "/report")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "CLOSED"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ALREADY_REPORTED"));

        JsonNode reports = getJson(adminToken, "/api/v1/admin/reports");
        JsonNode ghostReport = findByMatchId(reports, matchId);
        String reportId = ghostReport.get("id").asText();
        assertThat(ghostReport.path("creditsToRefund").asInt()).isEqualTo(1);
        assertThat(ghostReport.path("contact").path("phone").asText()).isEqualTo("666111222");

        mockMvc.perform(post("/api/v1/admin/reports/" + reportId + "/accept")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.walletBalance").value(10));

        mockMvc.perform(get("/api/v1/credits")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(10));
        mockMvc.perform(get("/api/v1/credits/transactions")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("REFUND"))
                .andExpect(jsonPath("$[0].amount").value(1));

        mockMvc.perform(post("/api/v1/admin/reports/" + reportId + "/accept")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("REPORT_ALREADY_RESOLVED"));

        JsonNode hostelries = getJson(adminToken, "/api/v1/admin/hostelries");
        assertThat(hostelries.toString()).contains("SUSPENDED");

        String outsiderToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("out"), Role.DISTRIBUTOR);
        upsertDistributor(outsiderToken, List.of(bebidas), List.of(restaurante));
        createCoverage(outsiderToken, "Zona Madrid", MADRID_ZONE, List.of(bebidas));
        mockMvc.perform(get("/api/v1/distributor/opportunities")
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/distributor/opportunities/" + matchId)
                        .header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        String limpieza = idByCode(catalog, "LIMPIEZA");
        String wrongCategoryDistributor = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("food"), Role.DISTRIBUTOR);
        upsertDistributor(wrongCategoryDistributor, List.of(limpieza), List.of(restaurante));
        createCoverage(wrongCategoryDistributor, "Zona Pontevedra 2", PONTEVEDRA_ZONE, List.of(limpieza));
        mockMvc.perform(get("/api/v1/distributor/opportunities")
                        .header("Authorization", "Bearer " + wrongCategoryDistributor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/api/v1/needs/" + needId + "/close")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/distributor/opportunities/" + matchId)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.needs.length()").value(1));
        mockMvc.perform(post("/api/v1/needs/" + alimentacionNeedId + "/close")
                        .header("Authorization", "Bearer " + hosteleroToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/distributor/opportunities/" + matchId)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unlocked").value(true))
                .andExpect(jsonPath("$.contact.phone").value("666111222"));
        JsonNode remainingMatches = getJson(hosteleroToken, "/api/v1/hostelries/me/matches");
        JsonNode accepted = findByDistributorId(remainingMatches, distributorId);
        assertThat(accepted.path("connectionAccepted").asBoolean()).isTrue();
        assertThat(accepted.path("distributor").path("phone").asText()).isEqualTo("986000111");
        assertThat(accepted.path("distributor").path("email").asText()).isEqualTo("ventas@atlantico.example");
    }

    @Test
    void rejectsInvalidAndOversizedCoverage() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("geo"), Role.DISTRIBUTOR);
        JsonNode catalog = getJson(token, "/api/v1/catalog/categories");
        JsonNode types = getJson(token, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        upsertDistributor(token, List.of(bebidas), List.of(idByCode(types, "RESTAURANTE")));

        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "tiny",
                                "polygon", Map.of("type", "Polygon", "coordinates", List.of(List.of(
                                        List.of(-8.6446, 42.4317),
                                        List.of(-8.6447, 42.4317),
                                        List.of(-8.6447, 42.4318),
                                        List.of(-8.6446, 42.4318),
                                        List.of(-8.6446, 42.4317)
                                ))),
                                "categoryIds", List.of(bebidas)
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("AREA_TOO_SMALL"));

        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "iberia",
                                "polygon", Map.of("type", "Polygon", "coordinates", List.of(List.of(
                                        List.of(-10.0, 35.0),
                                        List.of(5.0, 35.0),
                                        List.of(5.0, 44.0),
                                        List.of(-10.0, 44.0),
                                        List.of(-10.0, 35.0)
                                ))),
                                "categoryIds", List.of(bebidas)
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("AREA_TOO_LARGE"));
    }

    @Test
    void zoneCategoriesLimitMatchedNeeds() throws Exception {
        String hosteleroToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("zoneh"), Role.HOSTELER);
        JsonNode catalog = getJson(hosteleroToken, "/api/v1/catalog/categories");
        JsonNode types = getJson(hosteleroToken, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String alimentacion = idByCode(catalog, "ALIMENTACION");
        String restaurante = idByCode(types, "RESTAURANTE");

        upsertHostelry(hosteleroToken, restaurante, 42.4317, -8.6446);
        String bebidasNeedId = createAndActivateNeed(hosteleroToken, bebidas);
        createAndActivateNeed(hosteleroToken, alimentacion);

        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("zoned"), Role.DISTRIBUTOR);
        String distributorId = upsertDistributor(distributorToken, List.of(bebidas, alimentacion), List.of(restaurante));
        createCoverage(distributorToken, "Zona bebidas", PONTEVEDRA_ZONE, List.of(bebidas));

        JsonNode matches = getJson(hosteleroToken, "/api/v1/hostelries/me/matches");
        JsonNode grouped = findByDistributorId(matches, distributorId);
        assertThat(grouped.get("needs")).hasSize(1);
        assertThat(grouped.get("needs").get(0).get("id").asText()).isEqualTo(bebidasNeedId);
        assertThat(grouped.get("distributor").get("coverageAreaNames").get(0).asText())
                .contains("Zona bebidas")
                .contains("Bebidas");

        JsonNode opportunity = findById(getJson(distributorToken, "/api/v1/distributor/opportunities"), grouped.get("id").asText());
        assertThat(opportunity.get("needs")).hasSize(1);
        assertThat(opportunity.get("needs").get(0).get("category").get("code").asText()).isEqualTo("BEBIDAS");
    }

    @Test
    void zoneCategoriesMustBelongToCatalog() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("subset"), Role.DISTRIBUTOR);
        JsonNode catalog = getJson(token, "/api/v1/catalog/categories");
        JsonNode types = getJson(token, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String alimentacion = idByCode(catalog, "ALIMENTACION");
        upsertDistributor(token, List.of(bebidas), List.of(idByCode(types, "RESTAURANTE")));

        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Zona",
                                "polygon", Map.of("type", "Polygon", "coordinates", PONTEVEDRA_ZONE),
                                "categoryIds", List.of(alimentacion)
                        ))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_IN_CATALOG"));
    }

    @Test
    void hosteleroCannotReadDistributorOpportunities() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("nope"), Role.HOSTELER);
        mockMvc.perform(get("/api/v1/distributor/opportunities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    private void upsertHostelry(String token, String typeId, double lat, double lng) throws Exception {
        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", "Restaurante Barria",
                                "establishmentTypeId", typeId,
                                "latitude", lat,
                                "longitude", lng,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", "Ana",
                                "phone", "666111222",
                                "email", "contacto@barria.example"
                        ))))
                .andExpect(status().isOk());
    }

    private String createAndActivateNeed(String token, String categoryId) throws Exception {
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
        return needId;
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

    private void createCoverage(
            String token,
            String name,
            List<List<List<Double>>> polygon,
            List<String> categoryIds
    ) throws Exception {
        mockMvc.perform(post("/api/v1/distributor/coverage")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", name,
                                "polygon", Map.of("type", "Polygon", "coordinates", polygon),
                                "categoryIds", categoryIds
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categories.length()").value(categoryIds.size()));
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

    private JsonNode findByDistributorId(JsonNode matches, String distributorId) {
        for (JsonNode node : matches) {
            if (distributorId.equals(node.path("distributor").path("id").asText())) {
                return node;
            }
        }
        throw new AssertionError("No match for distributor " + distributorId);
    }

    private JsonNode findById(JsonNode opportunities, String matchId) {
        for (JsonNode node : opportunities) {
            if (matchId.equals(node.path("id").asText())) {
                return node;
            }
        }
        throw new AssertionError("No opportunity " + matchId);
    }

    private JsonNode findByMatchId(JsonNode reports, String matchId) {
        for (JsonNode node : reports) {
            if (matchId.equals(node.path("matchId").asText())) {
                return node;
            }
        }
        throw new AssertionError("No report for match " + matchId);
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
