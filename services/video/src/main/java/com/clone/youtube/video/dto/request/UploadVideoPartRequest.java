package com.clone.youtube.video.dto.request;

public record UploadVideoPartRequest(
        String videoId,

        Integer partNumber,

        Long partSize
) {
}
