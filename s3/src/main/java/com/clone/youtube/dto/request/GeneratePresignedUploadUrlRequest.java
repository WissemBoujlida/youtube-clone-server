package com.clone.youtube.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GeneratePresignedUploadUrlRequest(
        @NotBlank String s3Key,

        @NotBlank String s3Bucket,

        @NotBlank String contentType,

        @Positive @NotNull Long fileSize
) {
}
