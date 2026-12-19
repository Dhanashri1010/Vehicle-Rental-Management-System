package com.rental.vehicle_service.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String BASE64_SECRET = Base64.getEncoder()
            .encodeToString("test-secret-key-at-least-32-bytes-long-12345".getBytes());

    @Test
    void parseToken_validJwt_extractsUserIdEmailAndRoles() {
        JwtService jwtService = new JwtService(BASE64_SECRET);
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(BASE64_SECRET));

        String token = Jwts.builder()
                .subject("owner@example.com")
                .claim("userId", 15L)
                .claim("roles", List.of("OWNER", "RENTER"))
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(300)))
                .signWith(key)
                .compact();

        AuthenticatedUser user = jwtService.parseToken(token);

        assertEquals(15L, user.getUserId());
        assertEquals("owner@example.com", user.getEmail());
        assertTrue(user.hasRole("OWNER"));
        assertTrue(user.hasRole("RENTER"));
    }

    @Test
    void parseToken_expiredJwt_throwsJwtException() {
        JwtService jwtService = new JwtService(BASE64_SECRET);
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(BASE64_SECRET));

        String expiredToken = Jwts.builder()
                .subject("owner@example.com")
                .claim("userId", 15L)
                .claim("roles", List.of("OWNER"))
                .issuedAt(Date.from(Instant.now().minusSeconds(600)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(key)
                .compact();

        assertThrows(JwtException.class, () -> jwtService.parseToken(expiredToken));
    }
}
