package com.rental.vehicle_service.service;

import com.rental.vehicle_service.client.IdentityClient;
import com.rental.vehicle_service.client.IdentityUserResponse;
import com.rental.vehicle_service.exception.IdentityServiceUnavailableException;
import com.rental.vehicle_service.exception.InvalidSessionException;
import com.rental.vehicle_service.exception.UnauthorizedVehicleAccessException;
import com.rental.vehicle_service.security.AuthenticatedUser;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j // Lombok annotation that automatically creates a log object
@Service
public class IdentityVerificationService {

    private static final String ACTIVE = "ACTIVE";

    private final IdentityClient identityClient;

    public IdentityVerificationService(IdentityClient identityClient) {
        this.identityClient = identityClient;
    }

    /**
     * Confirms with Identity Service that this token is still valid and the account is still ACTIVE.
     * Call it before any sensitive operation.
     */
    public void requireActiveSession(AuthenticatedUser user) {
        fetchCurrentUser(user);
    }

    /**
     * Same as requireActiveSession, and also confirms that the account CURRENTLY has the role.
     * The roles inside the token can be up to an hour old, so this is the trustworthy check.
     */
    public void requireRole(AuthenticatedUser user, String requiredRole) {
        IdentityUserResponse current = fetchCurrentUser(user);

        if (!current.getRoles().contains(requiredRole)) {
            throw new UnauthorizedVehicleAccessException(
                    "Your account does not currently have the " + requiredRole + " role");
        }
    }

    private IdentityUserResponse fetchCurrentUser(AuthenticatedUser user) {
        IdentityUserResponse current;

        try {
            current = identityClient.getCurrentUser("Bearer " + user.getToken());

        } catch (FeignException.Unauthorized | FeignException.Forbidden ex) {
            // Identity refused the token: revoked, expired, or the account is suspended or blocked
            throw new InvalidSessionException("Your session is no longer valid. Please log in again.");

        } catch (FeignException.NotFound ex) {
            // User account no longer exists in Identity Service
            throw new InvalidSessionException("User account was not found. Please log in again.");

        } catch (FeignException ex) {
            // Identity is down, timed out, or answered with something we cannot use. Fail closed.
            throw new IdentityServiceUnavailableException(
                    "Your account could not be verified right now. Please try again later.", ex);
        }

        if (current == null || current.getId() == null
                || current.getRoles() == null || current.getAccountStatus() == null) {
            log.warn("Identity Service returned an unexpected reply. Missing fields: id={}, roles={}, accountStatus={}",
                    current == null || current.getId() == null ? "missing" : "present",
                    current == null || current.getRoles() == null ? "missing" : "present",
                    current == null || current.getAccountStatus() == null ? "missing" : "present");
            throw new IdentityServiceUnavailableException(
                    "Your account could not be verified right now. Please try again later.");
        }

        if (!current.getId().equals(user.getUserId())) {
            throw new InvalidSessionException("Your session is no longer valid. Please log in again.");
        }
        if (!ACTIVE.equals(current.getAccountStatus())) {
            throw new InvalidSessionException("Your account is not active.");
        }

        return current;
    }
}