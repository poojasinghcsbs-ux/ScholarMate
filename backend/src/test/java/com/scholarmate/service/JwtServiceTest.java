package com.scholarmate.service;

import com.scholarmate.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        // Strong test 256-bit secret key and 1 hour expiration
        String testSecret = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
        long testExpirationMs = 3600000;
        jwtService = new JwtService(testSecret, testExpirationMs);
    }

    @Test
    @DisplayName("Generate token and extract correct email subject")
    void generateToken_AndExtractEmail() {
        String email = "student@example.com";
        String token = jwtService.generateToken(email);

        assertNotNull(token);
        assertFalse(token.isBlank());

        String extractedEmail = jwtService.extractEmail(token);
        assertEquals(email, extractedEmail);
    }

    @Test
    @DisplayName("Validate token returns true for matching email")
    void validateToken_ValidEmail_ReturnsTrue() {
        String email = "student@example.com";
        String token = jwtService.generateToken(email);

        assertTrue(jwtService.validateToken(token, email));
        assertTrue(jwtService.validateToken(token, "STUDENT@EXAMPLE.COM")); // Case-insensitive check
    }

    @Test
    @DisplayName("Validate token returns false for non-matching email")
    void validateToken_MismatchEmail_ReturnsFalse() {
        String email = "student@example.com";
        String token = jwtService.generateToken(email);

        assertFalse(jwtService.validateToken(token, "wrong@example.com"));
    }

    @Test
    @DisplayName("isTokenValid returns false for malformed token string")
    void isTokenValid_MalformedToken_ReturnsFalse() {
        assertFalse(jwtService.isTokenValid("invalid.malformed.token"));
        assertFalse(jwtService.isTokenValid(null));
        assertFalse(jwtService.isTokenValid(""));
    }

    @Test
    @DisplayName("Expired token is recognized as invalid")
    void validateToken_ExpiredToken_ReturnsFalse() {
        // Create JwtService with negative expiration (already expired)
        JwtService expiredJwtService = new JwtService(
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970",
                -1000
        );
        String token = expiredJwtService.generateToken("student@example.com");

        assertFalse(expiredJwtService.isTokenValid(token));
    }
}
