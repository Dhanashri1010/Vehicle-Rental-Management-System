package com.rental.vehicle_service.security;

import java.util.Set;

public class AuthenticatedUser {

    private final Long userId;
    private final String email;
    private final Set<String> roles;
    private final String token;

    public AuthenticatedUser(Long userId, String email, Set<String> roles, String token) {
        this.userId = userId;
        this.email = email;
        this.roles = Set.copyOf(roles);
        this.token = token;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    // Plain role names exactly as in the token, for example OWNER (no ROLE_ prefix)
    public Set<String> getRoles() {
        return roles;
    }

    // The raw token. It is only used to ask Identity Service whether the token is still valid.
    public String getToken() {
        return token;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }
}