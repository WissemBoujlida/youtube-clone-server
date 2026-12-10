package com.clone.youtube.video.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Builder;

@Builder
public record UploadVideoRequest(
        @NotBlank String title,

        @NotBlank String description,

        @NotBlank String filename,

        @NotBlank String contentType,

        @NotNull @Positive Long size
) {
}
