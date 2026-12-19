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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class VehicleLifecycleAndAdminIntegrationTest {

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
    private String otherOwnerToken;
    private String adminToken;

    @BeforeEach
    void setUp() {
        ownerToken = generateToken(301L, "owner1@example.com", List.of("OWNER"));
        otherOwnerToken = generateToken(302L, "owner2@example.com", List.of("OWNER"));
        adminToken = generateToken(901L, "admin@example.com", List.of("ADMIN"));

        when(identityClient.getCurrentUser("Bearer " + ownerToken))
                .thenReturn(identityUser(301L, Set.of("OWNER")));
        when(identityClient.getCurrentUser("Bearer " + otherOwnerToken))
                .thenReturn(identityUser(302L, Set.of("OWNER")));
        when(identityClient.getCurrentUser("Bearer " + adminToken))
                .thenReturn(identityUser(901L, Set.of("ADMIN")));
    }

    @Test
    void fullVerificationLifecycle_documentsPhotosAndAdminModeration_workAsExpected() throws Exception {
        long vehicleId = createDraftVehicle("MH14LC1001");

        // Submitting without photo/documents fails
        mockMvc.perform(post("/api/owner/vehicles/{id}/submit", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        // Upload photo and verify owner can view & set primary
        MockMultipartFile photoFile = new MockMultipartFile(
                "file", "front.jpg", "image/jpeg", "fake-image-bytes".getBytes());
        MvcResult photoResult = mockMvc.perform(multipart("/api/owner/vehicles/{id}/photos", vehicleId)
                        .file(photoFile)
                        .param("photoType", "EXTERIOR")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.primaryPhoto").value(true))
                .andReturn();
        long photoId = objectMapper.readTree(photoResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/owner/vehicles/{id}/photos/{photoId}/file", vehicleId, photoId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));

        // Upload required documents (RC, Insurance, PUC for petrol)
        String nextYear = LocalDate.now().plusYears(1).toString();
        long rcDocId = uploadDocument(vehicleId, "REGISTRATION_CERTIFICATE", "RC-1001", nextYear);
        long insDocId = uploadDocument(vehicleId, "INSURANCE", "INS-1001", nextYear);
        long pucDocId = uploadDocument(vehicleId, "POLLUTION_CERTIFICATE", "PUC-1001", nextYear);

        // Other owner cannot view or delete documents
        mockMvc.perform(get("/api/owner/vehicles/{id}/documents", vehicleId)
                        .header("Authorization", "Bearer " + otherOwnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/owner/vehicles/{id}/documents/{docId}", vehicleId, rcDocId)
                        .header("Authorization", "Bearer " + otherOwnerToken))
                .andExpect(status().isForbidden());

        // Owner downloads own document
        mockMvc.perform(get("/api/owner/vehicles/{id}/documents/{docId}/file", vehicleId, rcDocId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // Submit for verification -> PENDING
        mockMvc.perform(post("/api/owner/vehicles/{id}/submit", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        // Non-admin cannot access admin endpoints
        mockMvc.perform(get("/api/admin/vehicles/pending")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());

        // Admin views pending list and vehicle details
        mockMvc.perform(get("/api/admin/vehicles/pending")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].verificationStatus").value("PENDING"));

        mockMvc.perform(get("/api/admin/vehicles/{id}", vehicleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.registrationNumber").value("MH14LC1001"));

        // Admin cannot approve before verifying documents
        mockMvc.perform(post("/api/admin/vehicles/{id}/approve", vehicleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Admin rejects RC document and requests correction
        mockMvc.perform(patch("/api/admin/vehicles/{id}/documents/{docId}/reject", vehicleId, rcDocId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Image is blurry\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(post("/api/admin/vehicles/{id}/request-correction", vehicleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Please re-upload a clear RC scan\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("CORRECTION_REQUESTED"));

        // Owner deletes rejected RC, uploads new RC, and resubmits
        mockMvc.perform(delete("/api/owner/vehicles/{id}/documents/{docId}", vehicleId, rcDocId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
        long newRcDocId = uploadDocument(vehicleId, "REGISTRATION_CERTIFICATE", "RC-1001-V2", nextYear);

        mockMvc.perform(post("/api/owner/vehicles/{id}/submit", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("PENDING"));

        // Admin verifies all three documents then approves
        for (long docId : List.of(newRcDocId, insDocId, pucDocId)) {
            mockMvc.perform(patch("/api/admin/vehicles/{id}/documents/{docId}/verify", vehicleId, docId)
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("VERIFIED"));
        }

        mockMvc.perform(post("/api/admin/vehicles/{id}/approve", vehicleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"remarks\":\"All documents verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verificationStatus").value("APPROVED"));

        // Owner activates, deactivates, activates again
        mockMvc.perform(post("/api/owner/vehicles/{id}/activate", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("ACTIVE"));

        mockMvc.perform(post("/api/owner/vehicles/{id}/deactivate", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("INACTIVE"));

        mockMvc.perform(post("/api/owner/vehicles/{id}/activate", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("ACTIVE"));

        // Admin suspends and reactivates
        mockMvc.perform(post("/api/admin/vehicles/{id}/suspend", vehicleId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Policy check\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("SUSPENDED"));

        mockMvc.perform(post("/api/owner/vehicles/{id}/activate", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/admin/vehicles/{id}/reactivate", vehicleId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("ACTIVE"));

        // Owner views history and archives
        mockMvc.perform(get("/api/owner/vehicles/{id}/history", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("REACTIVATED"));

        mockMvc.perform(post("/api/owner/vehicles/{id}/archive", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.listingStatus").value("ARCHIVED"));
    }

    private long createDraftVehicle(String regNumber) throws Exception {
        String payload = """
                {
                  "name": "TVS Jupiter",
                  "category": "SCOOTER",
                  "brand": "TVS",
                  "model": "Jupiter",
                  "manufacturingYear": 2023,
                  "registrationNumber": "%s",
                  "fuelType": "PETROL",
                  "transmission": "AUTOMATIC",
                  "seatingCapacity": 2,
                  "colour": "Grey",
                  "city": "Pune",
                  "area": "Wakad",
                  "pickupAddress": "Wakad Main Road, Pune",
                  "pricing": {
                    "dailyPrice": 400.00
                  }
                }
                """.formatted(regNumber);

        MvcResult result = mockMvc.perform(post("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long uploadDocument(long vehicleId, String docType, String docNumber, String expiryDate) throws Exception {
        MockMultipartFile docFile = new MockMultipartFile(
                "file", docType.toLowerCase() + ".pdf", "application/pdf", "pdf-bytes".getBytes());

        MvcResult result = mockMvc.perform(multipart("/api/owner/vehicles/{id}/documents", vehicleId)
                        .file(docFile)
                        .param("documentType", docType)
                        .param("documentNumber", docNumber)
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
