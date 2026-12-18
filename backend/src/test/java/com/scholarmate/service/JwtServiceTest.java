package com.scholarmate.service;

import com.scholarmate.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = "dGVzdC1vbmx5LXNlY3JldC1mb3ItdW5pdC10ZXN0cy0xMjM0NTY3ODkw";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        // 1 hour expiry; the key is used only in tests
        String testSecret = TEST_SECRET;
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
                TEST_SECRET,
                -1000
        );
        String token = expiredJwtService.generateToken("student@example.com");

        assertFalse(expiredJwtService.isTokenValid(token));
    }

    @Test
    @DisplayName("Refuses to start without a secret")
    void missingSecret_IsRejected() {
        IllegalStateException error =
                assertThrows(IllegalStateException.class, () -> new JwtService("", 3600000));
        assertTrue(error.getMessage().contains("JWT_SECRET is not set"));
    }

    @Test
    @DisplayName("Refuses the public example key")
    void publicExampleKey_IsRejected() {
        assertThrows(IllegalStateException.class, () -> new JwtService(
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970", 3600000));
    }

    @Test
    @DisplayName("Refuses a secret shorter than 32 bytes")
    void shortSecret_IsRejected() {
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 3600000));
    }

    @Test
    @DisplayName("A token signed with another key is invalid")
    void tokenFromOtherKey_IsInvalid() {
        JwtService other = new JwtService("YW5vdGhlci10ZXN0LW9ubHktc2VjcmV0LWtleS0xMjM0NTY3ODkwYWJj", 3600000);
        String token = other.generateToken("student@example.com");
        assertFalse(jwtService.isTokenValid(token));
    }
}
