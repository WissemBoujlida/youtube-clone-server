package com.clone.youtube.dto.response;

import jakarta.validation.constraints.NotBlank;

public record StartMultipartUploadResponse(
        @NotBlank String uploadId
) {
}
