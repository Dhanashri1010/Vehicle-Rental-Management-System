package com.rental.vehicle_service.controller;

import com.rental.vehicle_service.client.IdentityClient;
import com.rental.vehicle_service.client.IdentityUserResponse;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VehicleOperationsAndPublicIntegrationTest {

    private static final String TEST_JWT_SECRET;

    static {
        byte[] randomBytes = new byte[32];
        new SecureRandom().nextBytes(randomBytes);
        TEST_JWT_SECRET = Base64.getEncoder().encodeToString(randomBytes);
    }

    @DynamicPropertySource
    static void registerTestProperties(DynamicPropertyRegistry registry) {
        registry.add("app.jwt.secret", () -> TEST_JWT_SECRET);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdentityClient identityClient;

    private String ownerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        ownerToken = generateToken(401L, "ops-owner@example.com", List.of("OWNER"));
        adminToken = generateToken(902L, "ops-admin@example.com", List.of("ADMIN"));

        when(identityClient.getCurrentUser("Bearer " + ownerToken))
                .thenReturn(identityUser(401L, Set.of("OWNER")));
        when(identityClient.getCurrentUser("Bearer " + adminToken))
                .thenReturn(identityUser(902L, Set.of("ADMIN")));
    }

    @Test
    void availabilityMaintenanceDamageAndPublicSearch_enforceRulesAndPrivacy() throws Exception {
        long activeEvId = createActiveEv("KA01EV2025", "Bengaluru", 600);
        long draftPetrolId = createDraftPetrol("KA01PT2026", "Bengaluru", 350);

        // Upload exterior photo & damage record + damage photo on active EV
        MockMultipartFile exterior = new MockMultipartFile(
                "file", "ev.png", "image/png", "png-image".getBytes());
        MvcResult extRes = mockMvc.perform(multipart("/api/owner/vehicles/{id}/photos", activeEvId)
                        .file(exterior)
                        .param("photoType", "EXTERIOR")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andReturn();
        long exteriorPhotoId = objectMapper.readTree(extRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult dmgRes = mockMvc.perform(post("/api/owner/vehicles/{id}/damage-records", activeEvId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Minor scratch on left panel\",\"severity\":\"MINOR\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andReturn();
        long damageId = objectMapper.readTree(dmgRes.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile dmgPhoto = new MockMultipartFile(
                "file", "scratch.jpg", "image/jpeg", "dmg-image".getBytes());
        MvcResult dmgPhotoRes = mockMvc.perform(multipart("/api/owner/vehicles/{id}/photos", activeEvId)
                        .file(dmgPhoto)
                        .param("photoType", "DAMAGE")
                        .param("damageRecordId", String.valueOf(damageId))
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.primaryPhoto").value(false))
                .andReturn();
        long damagePhotoId = objectMapper.readTree(dmgPhotoRes.getResponse().getContentAsString()).get("id").asLong();

        // Update damage to REPAIRED
        mockMvc.perform(patch("/api/owner/vehicles/{id}/damage-records/{damageId}", activeEvId, damageId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REPAIRED\",\"repairNotes\":\"Buffed and repainted\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REPAIRED"))
                .andExpect(jsonPath("$.repairedAt").isNotEmpty())
                .andExpect(jsonPath("$.photos.length()").value(1));

        // Availability block creation & overlap rejection
        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        Instant end = start.plus(2, ChronoUnit.DAYS);

        MvcResult blockRes = mockMvc.perform(post("/api/owner/vehicles/{id}/availability-blocks", activeEvId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startTime": "%s",
                                  "endTime": "%s",
                                  "reason": "PERSONAL_USE",
                                  "note": "Weekend trip"
                                }
                                """.formatted(start, end)))
                .andExpect(status().isCreated())
                .andReturn();
        long blockId = objectMapper.readTree(blockRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/owner/vehicles/{id}/availability-blocks", activeEvId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startTime": "%s",
                                  "endTime": "%s",
                                  "reason": "TRAVEL"
                                }
                                """.formatted(start.plus(1, ChronoUnit.HOURS), end.plus(1, ChronoUnit.HOURS))))
                .andExpect(status().isConflict());

        // Public availability check is false during block, true after deleting block
        mockMvc.perform(get("/api/vehicles/{id}/availability", activeEvId)
                        .param("startTime", start.toString())
                        .param("endTime", end.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(delete("/api/owner/vehicles/{id}/availability-blocks/{blockId}", activeEvId, blockId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        // Maintenance record blocks availability until completed
        Instant mStart = start.plus(5, ChronoUnit.DAYS);
        Instant mEnd = mStart.plus(1, ChronoUnit.DAYS);
        MvcResult maintRes = mockMvc.perform(post("/api/owner/vehicles/{id}/maintenance", activeEvId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maintenanceType": "BATTERY_SERVICE",
                                  "description": "Routine battery check",
                                  "startTime": "%s",
                                  "endTime": "%s"
                                }
                                """.formatted(mStart, mEnd)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        long maintId = objectMapper.readTree(maintRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/vehicles/{id}/availability", activeEvId)
                        .param("startTime", mStart.toString())
                        .param("endTime", mEnd.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        mockMvc.perform(post("/api/owner/vehicles/{id}/maintenance/{maintId}/complete", activeEvId, maintId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(get("/api/vehicles/{id}/availability", activeEvId)
                        .param("startTime", mStart.toString())
                        .param("endTime", mEnd.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        // Public search shows ONLY approved+active vehicles matching filters
        mockMvc.perform(get("/api/vehicles")
                        .param("city", "bengaluru")
                        .param("electric", "true")
                        .param("minRangeKm", "100")
                        .param("maxDailyPrice", "700"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) activeEvId)))
                .andExpect(jsonPath("$.content[*].id", not(hasItem((int) draftPetrolId))))
                .andExpect(jsonPath("$.content[0].registrationNumber").doesNotExist())
                .andExpect(jsonPath("$.content[0].pickupAddress").doesNotExist());

        // Public detail hides private fields, rounds coordinates, excludes damage photos
        mockMvc.perform(get("/api/vehicles/{id}", activeEvId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verifiedBadge").value(true))
                .andExpect(jsonPath("$.latitude").value(12.97))
                .andExpect(jsonPath("$.longitude").value(77.59))
                .andExpect(jsonPath("$.registrationNumber").doesNotExist())
                .andExpect(jsonPath("$.pickupAddress").doesNotExist())
                .andExpect(jsonPath("$.documents").doesNotExist())
                .andExpect(jsonPath("$.rentalRules.ownerInstructions").doesNotExist())
                .andExpect(jsonPath("$.photos.length()").value(2))
                .andExpect(jsonPath("$.photos[*].photoType", not(hasItem("DAMAGE"))));

        // Draft vehicle cannot be viewed publicly
        mockMvc.perform(get("/api/vehicles/{id}", draftPetrolId))
                .andExpect(status().isNotFound());

        // Public photo file works for exterior photo, blocked (404) for damage photo
        mockMvc.perform(get("/api/vehicles/{id}/photos/{photoId}/file", activeEvId, exteriorPhotoId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/vehicles/{id}/photos/{photoId}/file", activeEvId, damagePhotoId))
                .andExpect(status().isNotFound());
    }

    private long createDraftPetrol(String reg, String city, int dailyPrice) throws Exception {
        String payload = """
                {
                  "name": "Honda Shine",
                  "category": "BIKE",
                  "brand": "Honda",
                  "model": "Shine",
                  "manufacturingYear": 2022,
                  "registrationNumber": "%s",
                  "fuelType": "PETROL",
                  "transmission": "MANUAL",
                  "engineCapacityCc": 125,
                  "seatingCapacity": 2,
                  "colour": "Black",
                  "city": "%s",
                  "area": "Indiranagar",
                  "pickupAddress": "100ft Road, Indiranagar",
                  "pricing": { "dailyPrice": %d }
                }
                """.formatted(reg, city, dailyPrice);

        MvcResult result = mockMvc.perform(post("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createActiveEv(String reg, String city, int dailyPrice) throws Exception {
        String payload = """
                {
                  "name": "Ather 450X",
                  "category": "ELECTRIC_SCOOTER",
                  "brand": "Ather",
                  "model": "450X",
                  "manufacturingYear": 2024,
                  "registrationNumber": "%s",
                  "fuelType": "ELECTRIC",
                  "transmission": "AUTOMATIC",
                  "seatingCapacity": 2,
                  "colour": "Green",
                  "city": "%s",
                  "area": "Koramangala",
                  "latitude": 12.971598,
                  "longitude": 77.594566,
                  "pickupAddress": "Secret Exact Gate #4, Koramangala",
                  "pricing": { "dailyPrice": %d },
                  "rentalRules": {
                    "helmetIncluded": true,
                    "helmetCount": 1,
                    "ownerInstructions": "Secret gate code 1234"
                  },
                  "evSpecification": {
                    "batteryCapacityKwh": 3.7,
                    "estimatedRangeKm": 110
                  }
                }
                """.formatted(reg, city, dailyPrice);

        MvcResult result = mockMvc.perform(post("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        long vehicleId = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile photo = new MockMultipartFile(
                "file", "initial.jpg", "image/jpeg", "initial-jpg".getBytes());
        mockMvc.perform(multipart("/api/owner/vehicles/{id}/photos", vehicleId)
                        .file(photo)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated());

        String nextYear = LocalDate.now().plusYears(1).toString();
        long rcId = uploadAndGetDocId(vehicleId, "REGISTRATION_CERTIFICATE", nextYear);
        long insId = uploadAndGetDocId(vehicleId, "INSURANCE", nextYear);

        mockMvc.perform(post("/api/owner/vehicles/{id}/submit", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/vehicles/{id}/documents/{docId}/verify", vehicleId, rcId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/admin/vehicles/{id}/documents/{docId}/verify", vehicleId, insId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/admin/vehicles/{id}/approve", vehicleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/owner/vehicles/{id}/activate", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());

        return vehicleId;
    }

    private long uploadAndGetDocId(long vehicleId, String docType, String expiryDate) throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", docType + ".pdf", "application/pdf", "pdf".getBytes());
        MvcResult result = mockMvc.perform(multipart("/api/owner/vehicles/{id}/documents", vehicleId)
                        .file(file)
                        .param("documentType", docType)
                        .param("expiryDate", expiryDate)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private IdentityUserResponse identityUser(Long id, Set<String> roles) {
        IdentityUserResponse user = new IdentityUserResponse();
        user.setId(id);
        user.setRoles(roles);
        user.setAccountStatus("ACTIVE");
        return user;
    }

    private String generateToken(Long userId, String email, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(TEST_JWT_SECRET));
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("roles", roles)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(key)
                .compact();
    }
}
