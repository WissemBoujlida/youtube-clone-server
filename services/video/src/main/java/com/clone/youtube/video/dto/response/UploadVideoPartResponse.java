package com.clone.youtube.video.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record UploadVideoPartResponse(
        String partUploadUrl,

        Instant expiresAt
) {
}
