package com.scholarmate.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentLinkSignerTest {

    private static final String SECRET = "ZGV2ZWxvcG1lbnQtb25seS1rZXktbm90LWZvci1wcm9kdWN0aW9uLTAxMjM0NTY3";
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private final DocumentLinkSigner signer = new DocumentLinkSigner(SECRET, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    @DisplayName("A fresh link opens its own document")
    void valid() {
        DocumentLinkSigner.SignedLink link = signer.sign(42);
        assertTrue(signer.isValid(42, link.expires(), link.signature()));
    }

    @Test
    @DisplayName("A link can't be moved to another document or a later time")
    void tampered() {
        DocumentLinkSigner.SignedLink link = signer.sign(42);
        assertFalse(signer.isValid(43, link.expires(), link.signature()));
        assertFalse(signer.isValid(42, link.expires() + 3600, link.signature()));
        assertFalse(signer.isValid(42, link.expires(), link.signature() + "x"));
        assertFalse(signer.isValid(42, link.expires(), null));
    }

    @Test
    @DisplayName("A link stops working after five minutes")
    void expires() {
        DocumentLinkSigner.SignedLink link = signer.sign(42);
        DocumentLinkSigner later = new DocumentLinkSigner(SECRET,
                Clock.fixed(NOW.plus(DocumentLinkSigner.LIFETIME).plusSeconds(1), ZoneOffset.UTC));
        assertFalse(later.isValid(42, link.expires(), link.signature()));
    }

    @Test
    @DisplayName("A link signed with another secret is refused")
    void otherSecret() {
        DocumentLinkSigner other = new DocumentLinkSigner("another-secret-that-is-long-enough-for-hmac-256",
                Clock.fixed(NOW, ZoneOffset.UTC));
        DocumentLinkSigner.SignedLink link = other.sign(42);
        assertFalse(signer.isValid(42, link.expires(), link.signature()));
    }
}
