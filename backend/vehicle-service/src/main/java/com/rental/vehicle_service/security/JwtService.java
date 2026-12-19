package com.rental.vehicle_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class JwtService {

    private final SecretKey key;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    /**
     * Checks the signature and the expiry of a token issued by Identity Service and returns the user in it.
     * Throws JwtException if the token is forged, tampered with, expired, malformed or missing a required claim.
     */
    public AuthenticatedUser parseToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        Object userIdClaim = claims.get("userId");
        if (!(userIdClaim instanceof Number userId)) {
            throw new JwtException("Token has no valid userId");
        }

        String email = claims.getSubject();
        if (email == null || email.isBlank()) {
            throw new JwtException("Token has no subject");
        }

        Object rolesClaim = claims.get("roles");
        if (!(rolesClaim instanceof List<?> roleList)) {
            throw new JwtException("Token has no roles");
        }

        Set<String> roles = new HashSet<>();
        for (Object role : roleList) {
            if (role instanceof String name && !name.isBlank()) {
                roles.add(name);
            }
        }

        return new AuthenticatedUser(userId.longValue(), email, roles, token);
    }
}