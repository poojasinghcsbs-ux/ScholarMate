
package com.scholarmate.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtService {

    /** Example key copied from many tutorials. Tokens signed with it can be forged by anyone. */
    private static final String PUBLIC_EXAMPLE_KEY =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private static final int MIN_KEY_BYTES = 32;

    private final SecretKey signingKey;
    private final long jwtExpiration;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.expiration-ms}") long jwtExpiration) {
        this.signingKey = buildSigningKey(secret);
        this.jwtExpiration = jwtExpiration;
    }

    /**
     * Accepts a Base64 secret or plain text of at least 32 bytes. Refuses to start without one,
     * so a deployment can never fall back to a shared default.
     */
    static SecretKey buildSigningKey(String secret) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET is not set. Generate one with: openssl rand -base64 48");
        }
        if (secret.trim().equalsIgnoreCase(PUBLIC_EXAMPLE_KEY)) {
            throw new IllegalStateException(
                    "JWT_SECRET is the public example key. Generate your own with: openssl rand -base64 48");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(secret.trim());
        } catch (RuntimeException notBase64) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET is too short. It needs at least " + MIN_KEY_BYTES + " bytes.");
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /** How long a new token stays valid, in milliseconds. */
    public long getExpirationMs() {
        return jwtExpiration;
    }

    public String generateToken(UserDetails userDetails) {
        return generateToken(userDetails.getUsername());
    }

    public String generateToken(String email) {
        return Jwts.builder()
                .subject(email)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(signingKey)
                .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractEmail(String token) {
        try {
            return extractUsername(token);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        try {
            String username = extractUsername(token);
            return username != null
                    && username.equalsIgnoreCase(userDetails.getUsername())
                    && extractExpiration(token).after(new Date());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public boolean isTokenValid(String token) {
        try {
            return extractExpiration(token).after(new Date());
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public boolean validateToken(String token, String expectedEmail) {
        String tokenEmail = extractEmail(token);
        return tokenEmail != null
                && tokenEmail.equalsIgnoreCase(expectedEmail)
                && isTokenValid(token);
    }

    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver) {

        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        return claimsResolver.apply(claims);
    }
}
