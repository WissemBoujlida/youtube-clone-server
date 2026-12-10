package com.clone.youtube.video.dto.response;

import lombok.Builder;

import java.time.Instant;

@Builder
public record UploadVideoResponse(
        String uploadUrl,

        String videoId,

        Instant expiresAt
) {
}
