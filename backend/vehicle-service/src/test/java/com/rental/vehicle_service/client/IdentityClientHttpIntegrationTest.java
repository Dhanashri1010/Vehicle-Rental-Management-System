package com.rental.vehicle_service.client;

import com.rental.vehicle_service.exception.IdentityServiceUnavailableException;
import com.rental.vehicle_service.exception.InvalidSessionException;
import com.rental.vehicle_service.security.AuthenticatedUser;
import com.rental.vehicle_service.service.IdentityVerificationService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class IdentityClientHttpIntegrationTest {

    private static final HttpServer MOCK_IDENTITY_SERVER;
    private static final AtomicInteger RESPONSE_STATUS = new AtomicInteger(200);
    private static final AtomicReference<String> RESPONSE_BODY = new AtomicReference<>("");
    private static final AtomicInteger DELAY_MS = new AtomicInteger(0);
    private static final AtomicReference<String> CAPTURED_AUTH_HEADER = new AtomicReference<>();

    static {
        try {
            MOCK_IDENTITY_SERVER = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            MOCK_IDENTITY_SERVER.setExecutor(Executors.newCachedThreadPool());
            MOCK_IDENTITY_SERVER.createContext("/api/users/me", exchange -> {
                CAPTURED_AUTH_HEADER.set(exchange.getRequestHeaders().getFirst("Authorization"));
                int delay = DELAY_MS.get();
                if (delay > 0) {
                    try {
                        Thread.sleep(delay);
                    } catch (InterruptedException ignored) {
                        Thread.currentThread().interrupt();
                    }
                }
                byte[] bytes = RESPONSE_BODY.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(RESPONSE_STATUS.get(), bytes.length);
                try (OutputStream out = exchange.getResponseBody()) {
                    out.write(bytes);
                }
            });
            MOCK_IDENTITY_SERVER.start();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to start test HTTP server", ex);
        }
    }

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        byte[] randomBytes = new byte[32];
        new SecureRandom().nextBytes(randomBytes);
        registry.add("app.jwt.secret", () -> Base64.getEncoder().encodeToString(randomBytes));
        registry.add("app.identity.base-url",
                () -> "http://localhost:" + MOCK_IDENTITY_SERVER.getAddress().getPort());
        registry.add("spring.cloud.openfeign.client.config.default.connect-timeout", () -> "500");
        registry.add("spring.cloud.openfeign.client.config.default.read-timeout", () -> "500");
    }

    @AfterAll
    static void tearDownServer() {
        MOCK_IDENTITY_SERVER.stop(0);
    }

    @Autowired
    private IdentityVerificationService identityVerificationService;

    private AuthenticatedUser ownerUser;

    @BeforeEach
    void resetServerState() {
        DELAY_MS.set(0);
        RESPONSE_STATUS.set(200);
        CAPTURED_AUTH_HEADER.set(null);
        ownerUser = new AuthenticatedUser(55L, "owner@example.com", Set.of("OWNER"), "sample-jwt-token");
    }

    @Test
    void feignClient_validIdentityResponse_forwardsBearerHeaderAndVerifiesRole() {
        RESPONSE_STATUS.set(200);
        RESPONSE_BODY.set("""
                {
                  "id": 55,
                  "fullName": "Rahul Sharma",
                  "email": "o*****@example.com",
                  "mobile": "******1234",
                  "roles": ["OWNER", "RENTER"],
                  "accountStatus": "ACTIVE",
                  "emailVerified": true,
                  "mobileVerified": true
                }
                """);

        assertDoesNotThrow(() -> identityVerificationService.requireRole(ownerUser, "OWNER"));
        assertEquals("Bearer sample-jwt-token", CAPTURED_AUTH_HEADER.get());
    }

    @Test
    void feignClient_unauthorizedResponse_throwsInvalidSessionException() {
        RESPONSE_STATUS.set(401);
        RESPONSE_BODY.set("{\"status\":401,\"message\":\"Unauthorized\"}");

        assertThrows(InvalidSessionException.class,
                () -> identityVerificationService.requireActiveSession(ownerUser));
    }

    @Test
    void feignClient_notFoundResponse_throwsInvalidSessionException() {
        RESPONSE_STATUS.set(404);
        RESPONSE_BODY.set("{\"status\":404,\"message\":\"User not found\"}");

        assertThrows(InvalidSessionException.class,
                () -> identityVerificationService.requireActiveSession(ownerUser));
    }

    @Test
    void feignClient_serviceUnavailableResponse_throwsIdentityServiceUnavailableException() {
        RESPONSE_STATUS.set(503);
        RESPONSE_BODY.set("{\"status\":503,\"message\":\"Unavailable\"}");

        assertThrows(IdentityServiceUnavailableException.class,
                () -> identityVerificationService.requireActiveSession(ownerUser));
    }

    @Test
    void feignClient_invalidJsonResponse_throwsIdentityServiceUnavailableException() {
        RESPONSE_STATUS.set(200);
        RESPONSE_BODY.set("{\"unexpected\":\"shape\"}");

        assertThrows(IdentityServiceUnavailableException.class,
                () -> identityVerificationService.requireActiveSession(ownerUser));
    }

    @Test
    void feignClient_readTimeout_throwsIdentityServiceUnavailableException() {
        DELAY_MS.set(1200);
        RESPONSE_STATUS.set(200);
        RESPONSE_BODY.set("{\"id\":55,\"roles\":[\"OWNER\"],\"accountStatus\":\"ACTIVE\"}");

        assertThrows(IdentityServiceUnavailableException.class,
                () -> identityVerificationService.requireActiveSession(ownerUser));
    }
}
