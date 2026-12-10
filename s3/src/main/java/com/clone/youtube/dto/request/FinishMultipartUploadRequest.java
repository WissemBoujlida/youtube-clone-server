package com.clone.youtube.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record FinishMultipartUploadRequest(
        @NotBlank String s3Key,

        @NotBlank String s3Bucket,

        @NotEmpty List<UploadedPart> parts
) {
    public record UploadedPart(
            @NotNull @Positive Integer partNumber,

            @NotBlank String eTag
    ) {

    }
}