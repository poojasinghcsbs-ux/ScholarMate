package com.scholarmate.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

/**
 * Signs links to a document so a browser can open it in a new tab without the login token.
 * A link names one document, stops working after {@link #LIFETIME}, and can't be changed to
 * point at another document or a later time without breaking the signature.
 */
@Component
public class DocumentLinkSigner {

    public static final Duration LIFETIME = Duration.ofMinutes(5);

    private final byte[] key;
    private final Clock clock;

    public DocumentLinkSigner(@Value("${app.jwt.secret:}") String secret, Clock clock) {
        // A key of its own, derived from the JWT secret, so a link signature is never a valid token part.
        this.key = hmac(JwtService.buildSigningKey(secret).getEncoded(), "scholarmate-document-links");
        this.clock = clock;
    }

    public record SignedLink(long expires, String signature) {
    }

    public SignedLink sign(long documentId) {
        long expires = clock.instant().plus(LIFETIME).getEpochSecond();
        return new SignedLink(expires, signature(documentId, expires));
    }

    /** True only for an unexpired link signed for this document. */
    public boolean isValid(long documentId, long expires, String signature) {
        if (signature == null || Instant.ofEpochSecond(expires).isBefore(clock.instant())) {
            return false;
        }
        byte[] expected = signature(documentId, expires).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(expected, signature.getBytes(StandardCharsets.US_ASCII));
    }

    private String signature(long documentId, long expires) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hmac(key, documentId + ":" + expires));
    }

    private static byte[] hmac(byte[] key, String message) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(message.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
