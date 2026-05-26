package com.createsend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.createsend.exception.RateLimitedException;
import org.junit.jupiter.api.Test;

class CreateSendClientTest {

    @Test
    void withApiKey_blankKey_throwsIllegalArgument() {
        assertThatThrownBy(() -> CreateSendClient.withApiKey("").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("apiKey");
    }

    @Test
    void withApiKey_validKey_builds() {
        CreateSendClient client = CreateSendClient.withApiKey("abc123").build();
        assertThat(client).isNotNull();
        assertThat(client.getHttpClient()).isNotNull();
    }

    @Test
    void withOAuth_nullCredentials_throwsIllegalArgument() {
        assertThatThrownBy(() -> CreateSendClient.withOAuth(null).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rateLimitedException_storesRetryAfter() {
        RateLimitedException ex = new RateLimitedException(42);
        assertThat(ex.getRetryAfterSeconds()).isEqualTo(42);
        assertThat(ex.getStatusCode()).isEqualTo(429);
    }
}
