package com.clone.youtube.transcoder.dto.event;

import lombok.Builder;

@Builder
public record VideoUploadedEventPayload(
        String videoId,

        String s3Bucket,

        String s3Key,

        String contentType,

        Long size,

        String eTag
) {
}
