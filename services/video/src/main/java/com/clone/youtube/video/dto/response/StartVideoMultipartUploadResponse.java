package com.clone.youtube.video.dto.response;

import lombok.Builder;

@Builder
public record StartVideoMultipartUploadResponse(
        String videoId,
        
        String uploadId
) {
}
