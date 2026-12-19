package com.rental.vehicle_service.service;

import com.rental.vehicle_service.client.IdentityClient;
import com.rental.vehicle_service.client.IdentityUserResponse;
import com.rental.vehicle_service.exception.IdentityServiceUnavailableException;
import com.rental.vehicle_service.exception.InvalidSessionException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.security.AuthenticatedUser;
import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentityVerificationServiceTest {

    @Mock
    private IdentityClient identityClient;

    @InjectMocks
    private IdentityVerificationService verificationService;

    private AuthenticatedUser ownerUser;

    @BeforeEach
    void setUp() {
        ownerUser = new AuthenticatedUser(101L, "owner@example.com", Set.of("OWNER"), "jwt-token");
    }

    @Test
    void requireRole_activeUserWithMatchingRole_succeeds() {
        when(identityClient.getCurrentUser("Bearer jwt-token"))
                .thenReturn(userResponse(101L, Set.of("OWNER"), "ACTIVE"));

        assertDoesNotThrow(() -> verificationService.requireRole(ownerUser, "OWNER"));
    }

    @Test
    void requireRole_missingRequiredRole_throwsUnauthorizedVehicleAccessException() {
        when(identityClient.getCurrentUser("Bearer jwt-token"))
                .thenReturn(userResponse(101L, Set.of("RENTER"), "ACTIVE"));

        assertThrows(UnauthorizedVehicleAccessException.class,
                () -> verificationService.requireRole(ownerUser, "OWNER"));
    }

    @Test
    void requireActiveSession_unauthorizedFromIdentity_throwsInvalidSessionException() {
        Request request = dummyRequest();
        FeignException unauthorized = new FeignException.Unauthorized(
                "Unauthorized", request, null, Map.of());
        when(identityClient.getCurrentUser("Bearer jwt-token")).thenThrow(unauthorized);

        assertThrows(InvalidSessionException.class,
                () -> verificationService.requireActiveSession(ownerUser));
    }

    @Test
    void requireActiveSession_notFoundFromIdentity_throwsInvalidSessionException() {
        Request request = dummyRequest();
        FeignException notFound = new FeignException.NotFound(
                "Not Found", request, null, Map.of());
        when(identityClient.getCurrentUser("Bearer jwt-token")).thenThrow(notFound);

        assertThrows(InvalidSessionException.class,
                () -> verificationService.requireActiveSession(ownerUser));
    }

    @Test
    void requireActiveSession_timeoutOrServiceDown_throwsIdentityServiceUnavailableException() {
        Request request = dummyRequest();
        RetryableException timeout = new RetryableException(
                -1, "Read timed out", Request.HttpMethod.GET, (Long) null, request);
        when(identityClient.getCurrentUser("Bearer jwt-token")).thenThrow(timeout);

        assertThrows(IdentityServiceUnavailableException.class,
                () -> verificationService.requireActiveSession(ownerUser));
    }

    @Test
    void requireActiveSession_incompleteResponse_throwsIdentityServiceUnavailableException() {
        IdentityUserResponse incomplete = new IdentityUserResponse();
        incomplete.setId(101L);
        when(identityClient.getCurrentUser("Bearer jwt-token")).thenReturn(incomplete);

        assertThrows(IdentityServiceUnavailableException.class,
                () -> verificationService.requireActiveSession(ownerUser));
    }

    @Test
    void requireActiveSession_suspendedAccount_throwsInvalidSessionException() {
        when(identityClient.getCurrentUser("Bearer jwt-token"))
                .thenReturn(userResponse(101L, Set.of("OWNER"), "SUSPENDED"));

        assertThrows(InvalidSessionException.class,
                () -> verificationService.requireActiveSession(ownerUser));
    }

    private IdentityUserResponse userResponse(Long id, Set<String> roles, String status) {
        IdentityUserResponse response = new IdentityUserResponse();
        response.setId(id);
        response.setRoles(roles);
        response.setAccountStatus(status);
        return response;
    }

    private Request dummyRequest() {
        return Request.create(Request.HttpMethod.GET, "http://localhost:8081/api/users/me",
                Map.of(), null, StandardCharsets.UTF_8, null);
    }
}
