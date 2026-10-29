package com.platform.marketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.support.AbstractIntegrationTest;
import com.platform.support.AuthSupport;
import com.platform.users.Role;
import com.platform.users.User;
import com.platform.users.UserRepository;
import com.platform.users.UserStatus;
import jakarta.mail.BodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class IntroductionMailingTest extends AbstractIntegrationTest {

    private static final List<List<List<Double>>> PONTEVEDRA_ZONE = List.of(List.of(
            List.of(-8.80, 42.30),
            List.of(-8.40, 42.30),
            List.of(-8.40, 42.60),
            List.of(-8.80, 42.60),
            List.of(-8.80, 42.30)
    ));

    private static final byte[] PDF = "%PDF-1.4\n1 0 obj<<>>endobj\n".getBytes(StandardCharsets.UTF_8);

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
    void editableTextBulkSendAndGroupWithUploadCatalog() throws Exception {
        JsonNode catalog = getJson(AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("cat"), Role.HOSTELER), "/api/v1/catalog/categories");
        JsonNode types = getJson(AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("typ"), Role.HOSTELER), "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String restaurante = idByCode(types, "RESTAURANTE");

        String hosteleroA = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("maila"), Role.HOSTELER);
        String hosteleroB = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("mailb"), Role.HOSTELER);
        upsertHostelry(hosteleroA, restaurante, "Restaurante Barria", "Ana", "ana.barria@example.com");
        upsertHostelry(hosteleroB, restaurante, "Taberna do Porto", "Bruno", "bruno.porto@example.com");
        createAndActivateNeed(hosteleroA, bebidas);
        createAndActivateNeed(hosteleroB, bebidas);

        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("maild"), Role.DISTRIBUTOR);
        String distributorId = upsertDistributor(distributorToken, List.of(bebidas), List.of(restaurante));
        mockMvc.perform(multipart("/api/v1/distributors/me/catalog")
                        .file(new MockMultipartFile("file", "perfil.pdf", "application/pdf", PDF))
                        .param("publicCatalog", "true")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk());
        createCoverage(distributorToken, "Zona Pontevedra", PONTEVEDRA_ZONE, List.of(bebidas));

        JsonNode matchesA = getJson(hosteleroA, "/api/v1/hostelries/me/matches");
        JsonNode matchesB = getJson(hosteleroB, "/api/v1/hostelries/me/matches");
        String matchA = findByDistributorId(matchesA, distributorId).get("id").asText();
        String matchB = findByDistributorId(matchesB, distributorId).get("id").asText();
        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + matchA + "/interest")
                        .header("Authorization", "Bearer " + hosteleroA))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + matchB + "/interest")
                        .header("Authorization", "Bearer " + hosteleroB))
                .andExpect(status().isOk());

        String adminToken = createAdminAndLogin();
        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "distributorId", distributorId,
                                "amount", 20,
                                "reason", "Mail test"
                        ))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/leads/" + matchA + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/leads/" + matchB + "/unlock")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/distributor/introductions/template")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usingDefaultBody").value(true))
                .andExpect(jsonPath("$.catalogAvailable").value(true));

        mockMvc.perform(put("/api/v1/distributor/introductions/template")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "subject", "Carta para {negocio}",
                                "body", "Hola {nombre}, te mando la carta de {empresa}."
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usingDefaultBody").value(false));

        JsonNode recipients = getJson(distributorToken, "/api/v1/distributor/introductions/recipients");
        assertThat(recipients).hasSize(2);

        mockMvc.perform(multipart("/api/v1/distributor/introductions")
                        .param("matchIds", matchA)
                        .param("subject", "Oferta para {negocio}")
                        .param("body", "Hola {nombre}, soy {contacto} de {empresa}.")
                        .param("catalogSource", "PROFILE")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sent").value(1))
                .andExpect(jsonPath("$.catalogAttached").value(true));

        MvcResult createdGroup = mockMvc.perform(post("/api/v1/distributor/mailing-groups")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Hosteleros Pontevedra"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Hosteleros Pontevedra"))
                .andReturn();
        String groupId = objectMapper.readTree(createdGroup.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/v1/distributor/mailing-groups/" + groupId + "/members")
                        .header("Authorization", "Bearer " + distributorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("matchIds", List.of(matchA, matchB)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(2));

        mockMvc.perform(multipart("/api/v1/distributor/introductions")
                        .file(new MockMultipartFile("file", "vinos-zona.pdf", "application/pdf", PDF))
                        .param("groupId", groupId)
                        .param("body", "Hola {nombre} de {negocio}: adjunto el catálogo de vinos de zona.")
                        .param("catalogSource", "UPLOAD")
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sent").value(2))
                .andExpect(jsonPath("$.catalogAttached").value(true))
                .andExpect(jsonPath("$.catalogFilename").value("vinos-zona.pdf"));

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        org.mockito.Mockito.verify(mailSender, atLeast(3)).send(captor.capture());
        List<MimeMessage> messages = captor.getAllValues();
        List<String> bodies = messages.stream().map(IntroductionMailingTest::uncheckedBody).toList();
        List<String> subjects = messages.stream().map(IntroductionMailingTest::subjectOf).toList();
        assertThat(bodies).anyMatch(text -> text.contains("soy") && text.contains("Ana"));
        assertThat(subjects).anyMatch(subject -> subject.contains("Barria"));

        List<String> groupBodies = messages.subList(messages.size() - 2, messages.size()).stream()
                .map(IntroductionMailingTest::uncheckedBody)
                .toList();
        assertThat(groupBodies).anyMatch(text -> text.contains("Ana") && text.contains("catálogo de vinos"));
        assertThat(groupBodies).anyMatch(text -> text.contains("Bruno") && text.contains("Taberna do Porto"));
        assertThat(filenames(messages.getLast())).contains("vinos-zona.pdf");

        mockMvc.perform(delete("/api/v1/distributor/mailing-groups/" + groupId + "/members/" + matchA)
                        .header("Authorization", "Bearer " + distributorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(1));
    }

    private void upsertHostelry(String token, String typeId, String tradeName, String contact, String email) throws Exception {
        mockMvc.perform(put("/api/v1/hostelries/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "tradeName", tradeName,
                                "establishmentTypeId", typeId,
                                "latitude", 42.4317,
                                "longitude", -8.6446,
                                "city", "Pontevedra",
                                "province", "Pontevedra",
                                "contactName", contact,
                                "phone", "666111222",
                                "email", email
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

    private String idByCode(JsonNode array, String code) {
        for (JsonNode node : array) {
            if (code.equals(node.get("code").asText())) {
                return node.get("id").asText();
            }
        }
        throw new IllegalStateException("Missing catalog code " + code);
    }

    private JsonNode findByDistributorId(JsonNode array, String distributorId) {
        for (JsonNode node : array) {
            if (distributorId.equals(node.get("distributor").get("id").asText())) {
                return node;
            }
        }
        throw new AssertionError("Match not found for distributor " + distributorId);
    }

    private static String uncheckedBody(MimeMessage message) {
        try {
            return bodyOf(message);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String subjectOf(MimeMessage message) {
        try {
            return message.getSubject();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String bodyOf(MimeMessage message) throws Exception {
        return textOf(message.getContent());
    }

    private static String textOf(Object content) throws Exception {
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof MimeMultipart multipart) {
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                out.append(textOf(multipart.getBodyPart(i).getContent()));
            }
            return out.toString();
        }
        return "";
    }

    private static List<String> filenames(MimeMessage message) throws Exception {
        List<String> names = new ArrayList<>();
        collectFilenames(message.getContent(), names);
        return names;
    }

    private static void collectFilenames(Object content, List<String> names) throws Exception {
        if (!(content instanceof MimeMultipart multipart)) {
            return;
        }
        for (int i = 0; i < multipart.getCount(); i++) {
            BodyPart part = multipart.getBodyPart(i);
            if (part.getFileName() != null) {
                names.add(part.getFileName());
            }
            collectFilenames(part.getContent(), names);
        }
    }
}
