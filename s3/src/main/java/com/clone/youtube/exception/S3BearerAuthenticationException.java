package com.clone.youtube.exception;

public class S3BearerAuthenticationException extends RuntimeException {
    public S3BearerAuthenticationException(String message, Throwable cause) {
        super(message, cause);
    }
}
