package com.createsend.auth;

import com.createsend.CreateSendClient;

/**
 * Callback interface for refreshing OAuth2 tokens.
 *
 * <p>Implement this and pass it to {@link
 * CreateSendClient.Builder#oauthRefresher(OAuth2TokenRefresher)} to
 * enable automatic token refresh on expiry.
 *
 * <pre>{@code
 * OAuth2TokenRefresher refresher = expiredCredentials -> {
 *     // call your token endpoint using the refresh token
 *     TokenResponse resp = myOAuthClient.refresh(expiredCredentials.getRefreshToken());
 *     return new OAuth2Credentials(resp.accessToken, resp.refreshToken, resp.expiresIn);
 * };
 * }</pre>
 */
@FunctionalInterface
public interface OAuth2TokenRefresher {

    /**
     * Exchange a refresh token for a new set of credentials.
     *
     * @param expired the credentials that have expired
     * @return fresh credentials
     * @throws Exception if the refresh request fails
     */
    OAuth2Credentials refresh(OAuth2Credentials expired) throws Exception;
}
