package com.clone.youtube.exception;

public class S3FileUploadException extends RuntimeException {

    public S3FileUploadException(String message, Throwable cause) {
        super(message, cause);
    }
}
