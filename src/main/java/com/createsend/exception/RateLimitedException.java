package com.createsend.exception;

/**
 * Thrown when the API returns HTTP 429 Too Many Requests.
 *
 * <p>Inspect {@link #getRetryAfterSeconds()} to implement backoff.
 */
public class RateLimitedException extends CreateSendApiException {

    private final int retryAfterSeconds;

    public RateLimitedException(int retryAfterSeconds) {
        super(429, "Rate limit exceeded. Retry after " + retryAfterSeconds + " seconds.");
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** Seconds to wait before retrying, as reported by the {@code Retry-After} response header. */
    public int getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
