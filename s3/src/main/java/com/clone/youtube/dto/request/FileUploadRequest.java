package com.clone.youtube.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.nio.file.Path;

public record FileUploadRequest(
        @NotNull Path source,

        @NotBlank String bucket,

        @NotBlank String key,

        @NotBlank String contentType,

        @NotNull @Positive Long contentLength
) {
}
