package com.createsend.exception;

/**
 * Thrown when the OAuth access token has expired and automatic refresh failed or was not
 * configured.
 */
public class ExpiredOAuthTokenException extends CreateSendApiException {

    public ExpiredOAuthTokenException() {
        super(401, "OAuth access token has expired. Refresh and retry.");
    }

    public ExpiredOAuthTokenException(Throwable cause) {
        super(401, "OAuth access token has expired. Refresh and retry.", cause);
    }
}
