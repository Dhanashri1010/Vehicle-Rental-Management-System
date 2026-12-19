package com.rental.identity_service.dto;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuthResponse {

    private String token;

    private String tokenType;

    private long expiresInSeconds;

    private UserResponse user;

    public AuthResponse() {
    }

    public AuthResponse(String token, String tokenType,
                        long expiresInSeconds, UserResponse user) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresInSeconds = expiresInSeconds;
        this.user = user;
    }
}