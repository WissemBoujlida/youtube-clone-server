package com.clone.youtube.transcriber.exception;

public class UnsupportedSampleRateException extends RuntimeException {
    public UnsupportedSampleRateException(String message, Throwable cause) {
        super(message, cause);
    }
}
