package com.createsend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.createsend.auth.OAuth2Credentials;
import com.createsend.auth.OAuth2TokenRefresher;
import com.createsend.exception.ExpiredOAuthTokenException;
import com.createsend.exception.RateLimitedException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Entry point for the Campaign Monitor Java SDK.
 *
 * <h2>API-key authentication</h2>
 *
 * <pre>{@code
 * CreateSendClient client = CreateSendClient.withApiKey("your-api-key").build();
 * }</pre>
 *
 * <h2>OAuth2 authentication</h2>
 *
 * <pre>{@code
 * OAuth2Credentials creds = new OAuth2Credentials(accessToken, refreshToken, expiresInSeconds);
 * CreateSendClient client = CreateSendClient.withOAuth(creds)
 *         .oauthRefresher(expired -> myTokenService.refresh(expired.getRefreshToken()))
 *         .build();
 * }</pre>
 *
 * <p>Once built, obtain a typed API object and call its methods:
 *
 * <pre>{@code
 * // The returned type is the generated com.createsend.api.*Api class.
 * // Cast or use var (Java 10+) as needed.
 * Object campaignsApi = client.api(com.createsend.api.CampaignsApi.class);
 * }</pre>
 */
public final class CreateSendClient {

    static final String BASE_URL = "https://api.createsend.com/api";

    private final HttpClient httpClient;
    private final Consumer<HttpRequest.Builder> requestInterceptor;
    private final Consumer<HttpResponse<?>> responseInterceptor;

    private CreateSendClient(Builder builder) {
        this.httpClient = builder.httpClient;
        this.requestInterceptor = builder.requestInterceptor;
        this.responseInterceptor = builder.responseInterceptor;
    }

    /**
     * Start building a client authenticated with an API key.
     *
     * <p>HTTP Basic auth: API key as username, {@code "x"} as password (per spec).
     */
    public static Builder withApiKey(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("apiKey must not be blank");
        }
        String encoded = Base64.getEncoder().encodeToString((apiKey + ":x").getBytes());
        Consumer<HttpRequest.Builder> interceptor =
                req -> req.header("Authorization", "Basic " + encoded);
        return new Builder(interceptor);
    }

    /**
     * Start building a client authenticated with OAuth2 credentials.
     *
     * <p>Supply an {@link OAuth2TokenRefresher} via
     * {@link Builder#oauthRefresher(OAuth2TokenRefresher)} to enable automatic token refresh.
     */
    public static Builder withOAuth(OAuth2Credentials credentials) {
        if (credentials == null) {
            throw new IllegalArgumentException("credentials must not be null");
        }
        AtomicReference<OAuth2Credentials> credRef = new AtomicReference<>(credentials);
        return new Builder(req -> {
            OAuth2Credentials current = credRef.get();
            req.header("Authorization", "Bearer " + current.getAccessToken());
        }).credentialsRef(credRef);
    }

    /**
     * Construct a generated API instance bound to this client's HTTP configuration.
     *
     * <p>Example:
     *
     * <pre>{@code
     * var api = client.api(com.createsend.api.CampaignsApi.class);
     * }</pre>
     *
     * @param apiClass the generated {@code *Api} class
     * @return configured instance
     */
    public <T> T api(Class<T> apiClass) {
        try {
            // Generated ApiClient is constructed separately; here we create the typed API wrapper.
            // The generated invoker package is com.createsend.api.invoker.ApiClient.
            Class<?> apiClientClass = Class.forName("com.createsend.api.invoker.ApiClient");
            Object apiClient = buildApiClient(apiClientClass);
            return apiClass.getConstructor(apiClientClass).newInstance(apiClient);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot instantiate " + apiClass.getName(), e);
        }
    }

    private Object buildApiClient(Class<?> apiClientClass) throws ReflectiveOperationException {
        Object apiClient = apiClientClass.getConstructor().newInstance();

        // Generated ApiClient already defaults to https://api.createsend.com/api.
        // Avoid setBasePath("https://...") because setBasePath expects only a path segment.

        // Install request interceptor (auth header injection)
        apiClientClass
                .getMethod("setRequestInterceptor", Consumer.class)
                .invoke(apiClient, requestInterceptor);

        // Install response interceptor (rate-limit + error mapping)
        apiClientClass
                .getMethod("setResponseInterceptor", Consumer.class)
                .invoke(apiClient, responseInterceptor);

        return apiClient;
    }

    /** Returns the underlying {@link HttpClient} for advanced use cases. */
    public HttpClient getHttpClient() {
        return httpClient;
    }

    /** Builder for {@link CreateSendClient}. */
    public static final class Builder {

        private final Consumer<HttpRequest.Builder> requestInterceptor;
        private AtomicReference<OAuth2Credentials> credentialsRef;
        private OAuth2TokenRefresher oauthRefresher;
        private Duration connectTimeout = Duration.ofSeconds(30);
        private Duration requestTimeout = Duration.ofSeconds(60);
        private HttpClient httpClient;
        private Consumer<HttpResponse<?>> responseInterceptor;

        private Builder(Consumer<HttpRequest.Builder> requestInterceptor) {
            this.requestInterceptor = requestInterceptor;
        }

        Builder credentialsRef(AtomicReference<OAuth2Credentials> ref) {
            this.credentialsRef = ref;
            return this;
        }

        /**
         * Supply a token refresh callback for OAuth2 sessions. When the current token expires,
         * this callback is invoked automatically before retrying the request.
         */
        public Builder oauthRefresher(OAuth2TokenRefresher refresher) {
            this.oauthRefresher = refresher;
            return this;
        }

        /** Override the TCP connect timeout (default 30 s). */
        public Builder connectTimeout(Duration timeout) {
            this.connectTimeout = timeout;
            return this;
        }

        /** Override the per-request timeout (default 60 s). */
        public Builder requestTimeout(Duration timeout) {
            this.requestTimeout = timeout;
            return this;
        }

        /** Supply a fully configured {@link HttpClient} (overrides timeout settings). */
        public Builder httpClient(HttpClient client) {
            this.httpClient = client;
            return this;
        }

        public CreateSendClient build() {
            if (httpClient == null) {
                httpClient =
                        HttpClient.newBuilder()
                                .connectTimeout(connectTimeout)
                                .followRedirects(HttpClient.Redirect.NORMAL)
                                .build();
            }

            AtomicReference<OAuth2Credentials> ref = this.credentialsRef;
            OAuth2TokenRefresher refresher = this.oauthRefresher;

            responseInterceptor = response -> {
                int status = response.statusCode();
                if (status == 429) {
                    String retryAfter =
                            response.headers().firstValue("Retry-After").orElse("60");
                    throw new RateLimitedException(parseRetryAfter(retryAfter));
                }
                if (status == 401 && ref != null) {
                    OAuth2Credentials current = ref.get();
                    if (current != null && current.isExpired()) {
                        if (refresher != null) {
                            try {
                                OAuth2Credentials fresh = refresher.refresh(current);
                                ref.set(fresh);
                            } catch (Exception ex) {
                                throw new ExpiredOAuthTokenException(ex);
                            }
                        } else {
                            throw new ExpiredOAuthTokenException();
                        }
                    }
                }
            };

            return new CreateSendClient(this);
        }

        private static int parseRetryAfter(String value) {
            try {
                return Integer.parseInt(value.trim());
            } catch (NumberFormatException e) {
                return 60;
            }
        }
    }

    static ObjectMapper defaultObjectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
}
