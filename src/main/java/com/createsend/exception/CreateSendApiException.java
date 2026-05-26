package com.createsend.exception;

/** Base runtime exception for all Campaign Monitor API errors. */
public class CreateSendApiException extends RuntimeException {

    private final int statusCode;

    public CreateSendApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public CreateSendApiException(int statusCode, String message, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
