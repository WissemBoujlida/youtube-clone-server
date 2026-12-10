package com.clone.youtube.dto.request;

import jakarta.validation.constraints.NotBlank;

public record StartMultipartUploadRequest(
        @NotBlank String s3Key,

        @NotBlank String s3Bucket,

        @NotBlank String contentType
) {
}
