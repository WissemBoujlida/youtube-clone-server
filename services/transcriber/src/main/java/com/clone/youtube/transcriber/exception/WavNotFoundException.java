package com.clone.youtube.transcriber.exception;

public class WavNotFoundException extends RuntimeException {
    public WavNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
