package com.clone.youtube.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record GeneratePresignedPartUploadUrlRequest(
        @NotBlank String s3Key,

        @NotBlank String s3Bucket,
        
        @NotNull @Positive Integer partNumber,

        @NotNull @Positive Long partSize
) {
}
