package com.clone.youtube.video.dto.request;

import com.clone.youtube.dto.request.FinishMultipartUploadRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record FinishVideoMultipartUploadRequest(
        @NotBlank String videoId,

        @NotEmpty List<FinishMultipartUploadRequest.UploadedPart> parts
) {

}
