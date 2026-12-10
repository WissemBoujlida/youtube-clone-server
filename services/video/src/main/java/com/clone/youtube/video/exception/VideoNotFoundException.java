package com.clone.youtube.video.exception;

public class VideoNotFoundException extends RuntimeException {

    public VideoNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
