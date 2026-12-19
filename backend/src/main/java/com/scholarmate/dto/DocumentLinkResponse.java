package com.scholarmate.dto;

import java.time.Instant;

/** A link that opens one document until {@code expiresAt}. {@code url} is relative to the API. */
public record DocumentLinkResponse(String url, Instant expiresAt) {
}
