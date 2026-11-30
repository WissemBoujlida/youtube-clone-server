package com.clone.youtube.exception;

public class FFmpegException extends RuntimeException {
    private final int exitCode;

    public FFmpegException(int exitCode, String message, Throwable cause) {
        super(message, cause);
        this.exitCode = exitCode;
    }

    public int getExitCode() {
        return exitCode;
    }
}
