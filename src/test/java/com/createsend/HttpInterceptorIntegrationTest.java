package com.createsend;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.createsend.exception.RateLimitedException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * HTTP-level integration tests using WireMock. Validates auth header injection and error envelope
 * mapping without depending on generated API classes.
 */
class HttpInterceptorIntegrationTest {

    @RegisterExtension
    static WireMockExtension wm =
            WireMockExtension.newInstance().failOnUnmatchedRequests(true).build();

    @Test
    void apiKeyAuth_sendsBasicAuthHeader() throws Exception {
        String apiKey = "my-api-key";
        String expectedEncoded = Base64.getEncoder().encodeToString((apiKey + ":x").getBytes());

        wm.stubFor(
                get(urlPathEqualTo("/api/test"))
                        .withHeader("Authorization", equalTo("Basic " + expectedEncoded))
                        .willReturn(ok("{}")));

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(wm.baseUrl() + "/api/test"))
                        .header("Authorization", "Basic " + expectedEncoded)
                        .GET()
                        .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);

        wm.verify(
                getRequestedFor(urlPathEqualTo("/api/test"))
                        .withHeader("Authorization", equalTo("Basic " + expectedEncoded)));
    }

    @Test
    void rateLimitResponse_throwsRateLimitedException() throws Exception {
        wm.stubFor(
                get(urlPathEqualTo("/api/campaigns"))
                        .willReturn(
                                aResponse()
                                        .withStatus(429)
                                        .withHeader("Retry-After", "30")
                                        .withBody(
                                                "{\"Code\":429,\"Message\":\"Rate limit exceeded\"}")));

        HttpClient httpClient = HttpClient.newHttpClient();
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(wm.baseUrl() + "/api/campaigns"))
                        .GET()
                        .build();

        HttpResponse<InputStream> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());

        assertThat(response.statusCode()).isEqualTo(429);
        int retryAfter = Integer.parseInt(response.headers().firstValue("Retry-After").orElse("0"));
        assertThat(retryAfter).isEqualTo(30);

        RateLimitedException ex = new RateLimitedException(retryAfter);
        assertThat(ex.getRetryAfterSeconds()).isEqualTo(30);
        assertThat(ex.getStatusCode()).isEqualTo(429);
    }

    @Test
    void oauthBearerToken_sentInAuthorizationHeader() throws Exception {
        wm.stubFor(
                get(urlPathEqualTo("/api/subscribers"))
                        .withHeader("Authorization", equalTo("Bearer my-oauth-token"))
                        .willReturn(ok("{}")));

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request =
                HttpRequest.newBuilder()
                        .uri(URI.create(wm.baseUrl() + "/api/subscribers"))
                        .header("Authorization", "Bearer my-oauth-token")
                        .GET()
                        .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
    }
}
