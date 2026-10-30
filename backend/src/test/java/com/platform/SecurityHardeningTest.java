package com.platform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.platform.auth.AuthToken;
import com.platform.auth.AuthTokenPurpose;
import com.platform.auth.AuthTokenRepository;
import com.platform.distributors.Distributor;
import com.platform.distributors.DistributorRepository;
import com.platform.distributors.DistributorStatus;
import com.platform.hostelries.Hostelry;
import com.platform.hostelries.HostelryRepository;
import com.platform.hostelries.HostelryStatus;
import com.platform.needs.Need;
import com.platform.needs.NeedExpiryJob;
import com.platform.needs.NeedRepository;
import com.platform.needs.NeedStatus;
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
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
class SecurityHardeningTest extends AbstractIntegrationTest {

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
    UserRepository userRepository;
    @Autowired
    HostelryRepository hostelryRepository;
    @Autowired
    DistributorRepository distributorRepository;
    @Autowired
    NeedRepository needRepository;
    @Autowired
    AuthTokenRepository authTokenRepository;
    @Autowired
    NeedExpiryJob needExpiryJob;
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
    void savingProfileDoesNotReactivateSuspendedHostelry() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("susp-h"), Role.HOSTELER);
        String typeId = idByCode(getJson(token, "/api/v1/catalog/establishment-types"), "RESTAURANTE");
        upsertHostelry(token, typeId);
        UUID userId = userId(token);
        Hostelry hostelry = hostelryRepository.findByUserId(userId).orElseThrow();
        hostelry.setStatus(HostelryStatus.SUSPENDED);
        hostelryRepository.saveAndFlush(hostelry);

        upsertHostelry(token, typeId);

        assertThat(hostelryRepository.findByUserId(userId).orElseThrow().getStatus())
                .isEqualTo(HostelryStatus.SUSPENDED);
    }

    @Test
    void suspendedDistributorCannotUnlock() throws Exception {
        Fixture fixture = openInterestedMatch();
        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("Authorization", "Bearer " + fixture.adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "distributorId", fixture.distributorId,
                                "amount", 5,
                                "reason", "test"
                        ))))
                .andExpect(status().isOk());

        Distributor distributor = distributorRepository.findById(UUID.fromString(fixture.distributorId)).orElseThrow();
        distributor.setStatus(DistributorStatus.SUSPENDED);
        distributorRepository.saveAndFlush(distributor);

        mockMvc.perform(post("/api/v1/leads/" + fixture.matchId + "/unlock")
                        .header("Authorization", "Bearer " + fixture.distributorToken))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DISTRIBUTOR_SUSPENDED"));
    }

    @Test
    void catalogStaysPrivateUntilTheConnectionIsAccepted() throws Exception {
        Fixture fixture = matchedCatalog();
        String strangerToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("stranger"), Role.HOSTELER);
        String typeId = idByCode(getJson(strangerToken, "/api/v1/catalog/establishment-types"), "RESTAURANTE");
        upsertHostelry(strangerToken, typeId, 40.4168, -3.7038);

        mockMvc.perform(get("/api/v1/distributors/" + fixture.distributorId + "/catalog")
                        .header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isForbidden());

        // Even a compatible hostelero cannot see it yet: the catalogue would reveal the brand.
        mockMvc.perform(get("/api/v1/distributors/" + fixture.distributorId + "/catalog")
                        .header("Authorization", "Bearer " + fixture.hosteleroToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void grantRejectsAmountsOverFiveHundred() throws Exception {
        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("grant-d"), Role.DISTRIBUTOR);
        JsonNode catalog = getJson(distributorToken, "/api/v1/catalog/categories");
        JsonNode types = getJson(distributorToken, "/api/v1/catalog/establishment-types");
        String distributorId = upsertDistributor(
                distributorToken,
                List.of(idByCode(catalog, "BEBIDAS")),
                List.of(idByCode(types, "RESTAURANTE"))
        );
        String adminToken = createAdminAndLogin();

        mockMvc.perform(post("/api/v1/admin/credits/grant")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "distributorId", distributorId,
                                "amount", 501,
                                "reason", "too much"
                        ))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void accountExportAndDelete() throws Exception {
        String email = AuthSupport.uniqueEmail("gdpr");
        String token = AuthSupport.registerAndToken(mockMvc, objectMapper, email, Role.HOSTELER);
        String typeId = idByCode(getJson(token, "/api/v1/catalog/establishment-types"), "RESTAURANTE");
        upsertHostelry(token, typeId);
        UUID id = userId(token);

        mockMvc.perform(get("/api/v1/account/export").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.hostelry.tradeName").value("Restaurante Barria"));

        mockMvc.perform(delete("/api/v1/account").header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        User deleted = userRepository.findById(id).orElseThrow();
        assertThat(deleted.getStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(deleted.getEmail()).startsWith("deleted+");
    }

    @Test
    void expiryJobMarksPastNeedsExpired() throws Exception {
        String token = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("exp"), Role.HOSTELER);
        JsonNode catalog = getJson(token, "/api/v1/catalog/categories");
        JsonNode types = getJson(token, "/api/v1/catalog/establishment-types");
        upsertHostelry(token, idByCode(types, "RESTAURANTE"));
        String needId = createAndActivateNeed(token, idByCode(catalog, "BEBIDAS"));

        Need need = needRepository.findById(UUID.fromString(needId)).orElseThrow();
        need.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        needRepository.saveAndFlush(need);

        needExpiryJob.expireDueNeeds();

        assertThat(needRepository.findById(UUID.fromString(needId)).orElseThrow().getStatus())
                .isEqualTo(NeedStatus.EXPIRED);
    }

    @Test
    void resetPasswordInvalidatesOldSession() throws Exception {
        String email = AuthSupport.uniqueEmail("reset");
        String token = AuthSupport.registerAndToken(mockMvc, objectMapper, email, Role.HOSTELER);
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        String raw = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        AuthToken reset = new AuthToken();
        reset.setUser(user);
        reset.setPurpose(AuthTokenPurpose.RESET_PASSWORD);
        reset.setTokenHash(sha256(raw));
        reset.setExpiresAt(Instant.now().plus(2, ChronoUnit.HOURS));
        authTokenRepository.saveAndFlush(reset);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", raw,
                                "password", "password2"
                        ))))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "password2"
                        ))))
                .andExpect(status().isOk());
    }

    @Test
    void verifyEmailActivatesPendingAccount() throws Exception {
        String email = AuthSupport.uniqueEmail("verify");
        AuthSupport.registerAndToken(mockMvc, objectMapper, email, Role.HOSTELER);
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        user.setStatus(UserStatus.PENDING);
        userRepository.saveAndFlush(user);
        String raw = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        AuthToken verify = new AuthToken();
        verify.setUser(user);
        verify.setPurpose(AuthTokenPurpose.VERIFY_EMAIL);
        verify.setTokenHash(sha256(raw));
        verify.setExpiresAt(Instant.now().plus(1, ChronoUnit.DAYS));
        authTokenRepository.saveAndFlush(verify);

        mockMvc.perform(post("/api/v1/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("token", raw))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.status").value("ACTIVE"))
                .andExpect(jsonPath("$.verificationRequired").value(false));

        assertThat(userRepository.findByEmailIgnoreCase(email).orElseThrow().getStatus())
                .isEqualTo(UserStatus.ACTIVE);
    }

    private Fixture openInterestedMatch() throws Exception {
        Fixture fixture = matchedCatalog();
        mockMvc.perform(post("/api/v1/hostelries/me/matches/" + fixture.matchId + "/interest")
                        .header("Authorization", "Bearer " + fixture.hosteleroToken))
                .andExpect(status().isOk());
        return fixture;
    }

    private Fixture matchedCatalog() throws Exception {
        String hosteleroToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("h-sec"), Role.HOSTELER);
        JsonNode catalog = getJson(hosteleroToken, "/api/v1/catalog/categories");
        JsonNode types = getJson(hosteleroToken, "/api/v1/catalog/establishment-types");
        String bebidas = idByCode(catalog, "BEBIDAS");
        String restaurante = idByCode(types, "RESTAURANTE");
        upsertHostelry(hosteleroToken, restaurante);
        createAndActivateNeed(hosteleroToken, bebidas);

        String distributorToken = AuthSupport.registerAndToken(
                mockMvc, objectMapper, AuthSupport.uniqueEmail("d-sec"), Role.DISTRIBUTOR);
        String distributorId = upsertDistributor(distributorToken, List.of(bebidas), List.of(restaurante));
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
                .andExpect(status().isOk());
        createCoverage(distributorToken, "Zona Pontevedra", PONTEVEDRA_ZONE, List.of(bebidas));

        JsonNode matches = getJson(hosteleroToken, "/api/v1/hostelries/me/matches");
        String matchId = findByDistributorId(matches, distributorId).get("id").asText();
        return new Fixture(hosteleroToken, distributorToken, createAdminAndLogin(), distributorId, matchId);
    }

    private UUID userId(String token) throws Exception {
        return UUID.fromString(getJson(token, "/api/v1/auth/me").get("id").asText());
    }

    private void upsertHostelry(String token, String typeId) throws Exception {
        upsertHostelry(token, typeId, 42.4317, -8.6446);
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
                .andExpect(status().isCreated());
    }

    private String createAdminAndLogin() throws Exception {
        String email = AuthSupport.uniqueEmail("admin-sec");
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

    private String idByCode(JsonNode array, String code) {
        for (JsonNode node : array) {
            if (code.equals(node.get("code").asText())) {
                return node.get("id").asText();
            }
        }
        throw new IllegalStateException("Missing catalog code " + code);
    }

    private String sha256(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }

    private record Fixture(
            String hosteleroToken,
            String distributorToken,
            String adminToken,
            String distributorId,
            String matchId
    ) {
    }
}
