package com.clone.youtube.transcoder.exception;

public class TranscodingException extends RuntimeException {
    public TranscodingException(String message, Throwable cause) {
        super(message, cause);
    }
}
