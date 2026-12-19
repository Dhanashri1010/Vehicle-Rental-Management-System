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
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OwnerVehicleControllerIntegrationTest {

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
    private String renterToken;

    @BeforeEach
    void setUp() {
        ownerToken = generateToken(101L, "owner@example.com", List.of("OWNER"));
        renterToken = generateToken(202L, "renter@example.com", List.of("RENTER"));

        IdentityUserResponse activeOwner = new IdentityUserResponse();
        activeOwner.setId(101L);
        activeOwner.setRoles(Set.of("OWNER"));
        activeOwner.setAccountStatus("ACTIVE");
        when(identityClient.getCurrentUser(anyString())).thenReturn(activeOwner);
    }

    @Test
    void allFiveOwnerApis_andSecurityRules_preserveExpectedContracts() throws Exception {
        // 1. Unauthenticated -> 401
        mockMvc.perform(get("/api/owner/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Non-OWNER role -> 403
        mockMvc.perform(get("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + renterToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 3. POST /api/owner/vehicles -> 201 Created
        String createPayload = """
                {
                  "name": "Honda Activa 6G",
                  "category": "SCOOTER",
                  "brand": "Honda",
                  "model": "Activa 6G",
                  "manufacturingYear": 2023,
                  "registrationNumber": "MH 12-XY 9876",
                  "fuelType": "PETROL",
                  "transmission": "AUTOMATIC",
                  "seatingCapacity": 2,
                  "colour": "Blue",
                  "city": "Pune",
                  "area": "Kothrud",
                  "pickupAddress": "Near Metro Station, Pune",
                  "program": {
                    "deliveryRiderEligible": true,
                    "commercialUseAllowed": false,
                    "usageRestrictions": "City limits only",
                    "upgradeEligible": true
                  },
                  "pricing": {
                    "dailyPrice": 450.00
                  }
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.registrationNumber").value("MH12XY9876"))
                .andExpect(jsonPath("$.verificationStatus").value("NOT_SUBMITTED"))
                .andExpect(jsonPath("$.listingStatus").value("DRAFT"))
                .andExpect(jsonPath("$.program.deliveryRiderEligible").value(true))
                .andExpect(jsonPath("$.program.upgradeEligible").value(true))
                .andExpect(jsonPath("$.program.rentToOwnEligible").doesNotExist())
                .andExpect(jsonPath("$.program.estimatedPurchasePrice").doesNotExist())
                .andExpect(jsonPath("$.program.ownershipTransferEligible").doesNotExist())
                .andExpect(jsonPath("$.pricing.dailyPrice").value(450.0))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long vehicleId = createdJson.get("id").asLong();

        // 4. GET /api/owner/vehicles -> 200 OK (PageResponse<VehicleSummaryResponse>)
        mockMvc.perform(get("/api/owner/vehicles")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "createdAt")
                        .param("direction", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(vehicleId))
                .andExpect(jsonPath("$.content[0].registrationNumber").value("MH12XY9876"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1));

        // 5. GET /api/owner/vehicles/{vehicleId} -> 200 OK (VehicleOwnerResponse)
        mockMvc.perform(get("/api/owner/vehicles/{vehicleId}", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(vehicleId))
                .andExpect(jsonPath("$.pickupAddress").value("Near Metro Station, Pune"))
                .andExpect(jsonPath("$.documents").isArray())
                .andExpect(jsonPath("$.photos").isArray());

        // 6. PUT /api/owner/vehicles/{vehicleId} -> 200 OK (VehicleOwnerResponse)
        String updatePayload = """
                {
                  "name": "Honda Activa 6G Deluxe",
                  "category": "SCOOTER",
                  "brand": "Honda",
                  "model": "Activa 6G",
                  "manufacturingYear": 2023,
                  "registrationNumber": "MH12XY9876",
                  "fuelType": "PETROL",
                  "transmission": "AUTOMATIC",
                  "seatingCapacity": 2,
                  "colour": "Matte Blue",
                  "city": "Pune",
                  "area": "Baner",
                  "pickupAddress": "Baner High Street, Pune"
                }
                """;

        mockMvc.perform(put("/api/owner/vehicles/{vehicleId}", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Honda Activa 6G Deluxe"))
                .andExpect(jsonPath("$.colour").value("Matte Blue"))
                .andExpect(jsonPath("$.area").value("Baner"));

        // 7. PUT /api/owner/vehicles/{vehicleId}/pricing -> 200 OK (PricingDto)
        String pricingPayload = """
                {
                  "dailyPrice": 550.00,
                  "weeklyPrice": 3200.00,
                  "securityDeposit": 1000.00
                }
                """;

        mockMvc.perform(put("/api/owner/vehicles/{vehicleId}/pricing", vehicleId)
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pricingPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyPrice").value(550.0))
                .andExpect(jsonPath("$.weeklyPrice").value(3200.0))
                .andExpect(jsonPath("$.securityDeposit").value(1000.0))
                .andExpect(jsonPath("$.minRentalHours").value(1))
                .andExpect(jsonPath("$.cancellationPolicy").value("MODERATE"));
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
