package com.scholarmate.dto;

import java.time.Instant;

/** Returned by login: the token to send as "Authorization: Bearer ...", and who it belongs to. */
public class AuthResponse {

    private String token;
    private String tokenType = "Bearer";
    private Instant expiresAt;
    private UserResponse user;

    public AuthResponse() {
    }

    public AuthResponse(String token, Instant expiresAt, UserResponse user) {
        this.token = token;
        this.expiresAt = expiresAt;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public UserResponse getUser() {
        return user;
    }
}
