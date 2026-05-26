package com.createsend.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class OAuth2CredentialsTest {

    @Test
    void freshCredentials_notExpired() {
        OAuth2Credentials creds = new OAuth2Credentials("token", "refresh", 3600);
        assertThat(creds.isExpired()).isFalse();
    }

    @Test
    void expiredCredentials_isExpired() {
        // expiresAt in the past
        OAuth2Credentials creds = new OAuth2Credentials("token", "refresh", Instant.now().minusSeconds(60));
        assertThat(creds.isExpired()).isTrue();
    }

    @Test
    void nearlyExpiredCredentials_treatedAsExpired() {
        // expires in 10 seconds — within the 30-second buffer
        OAuth2Credentials creds = new OAuth2Credentials("token", "refresh", Instant.now().plusSeconds(10));
        assertThat(creds.isExpired()).isTrue();
    }

    @Test
    void accessors_returnConstructedValues() {
        OAuth2Credentials creds = new OAuth2Credentials("access", "refresh", 3600);
        assertThat(creds.getAccessToken()).isEqualTo("access");
        assertThat(creds.getRefreshToken()).isEqualTo("refresh");
        assertThat(creds.getExpiresAt()).isAfter(Instant.now());
    }
}
