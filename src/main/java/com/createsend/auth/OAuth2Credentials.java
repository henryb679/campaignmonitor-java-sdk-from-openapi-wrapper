package com.createsend.auth;

import java.time.Instant;

/** Immutable snapshot of OAuth2 token state. */
public final class OAuth2Credentials {

    private final String accessToken;
    private final String refreshToken;
    private final Instant expiresAt;

    public OAuth2Credentials(String accessToken, String refreshToken, long expiresInSeconds) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = Instant.now().plusSeconds(expiresInSeconds);
    }

    public OAuth2Credentials(String accessToken, String refreshToken, Instant expiresAt) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresAt = expiresAt;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isExpired() {
        // 30-second buffer to avoid races
        return Instant.now().isAfter(expiresAt.minusSeconds(30));
    }
}
