package com.clone.youtube.dto.response;

import java.time.Instant;

public record GeneratePresignedPartUploadUrlResponse(
        String partUploadUrl,

        Instant expiresAt
) {
}
