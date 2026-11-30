package com.clone.youtube.exception;

public class FFprobeException extends RuntimeException {
    private final int exitCode;

    public FFprobeException(int exitCode, String message, Throwable cause) {
        super(message, cause);
        this.exitCode = exitCode;
    }

    public int getExitCode() {
        return exitCode;
    }
}
