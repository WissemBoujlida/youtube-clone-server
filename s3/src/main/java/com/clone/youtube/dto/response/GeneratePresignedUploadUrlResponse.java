package com.clone.youtube.dto.response;

import java.time.Instant;

public record GeneratePresignedUploadUrlResponse(
        String uploadUrl,
        Instant expiresAt
) {

}
