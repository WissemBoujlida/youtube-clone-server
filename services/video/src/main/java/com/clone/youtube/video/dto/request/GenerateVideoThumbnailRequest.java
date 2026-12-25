package com.clone.youtube.video.dto.request;

import jakarta.validation.constraints.NotBlank;

public record GenerateVideoThumbnailRequest(
        @NotBlank String prompt
) {
}
