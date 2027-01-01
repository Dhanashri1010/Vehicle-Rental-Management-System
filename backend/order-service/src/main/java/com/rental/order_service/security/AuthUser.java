package com.rental.order_service.security;

import lombok.*;
import java.util.Set;

@Getter @AllArgsConstructor
public class AuthUser {
    private final Long userId;
    private final Set<String> roles;
    private final String token;
    public boolean isAdmin() { return roles.contains("ADMIN"); }
}
