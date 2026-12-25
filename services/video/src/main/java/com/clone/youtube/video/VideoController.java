package com.clone.youtube.video;

import com.clone.youtube.video.dto.request.*;
import com.clone.youtube.video.dto.response.StartVideoMultipartUploadResponse;
import com.clone.youtube.video.dto.response.UploadVideoPartResponse;
import com.clone.youtube.video.dto.response.UploadVideoResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/videos")
@RequiredArgsConstructor
public class VideoController {
    private final VideoService videoService;

    @PostMapping
    public ResponseEntity<UploadVideoResponse> uploadVideo(
            @Valid @RequestBody UploadVideoRequest request
    ) {
        return ResponseEntity.ok(videoService.createVideo(request));
    }

    @GetMapping("/{videoId}")
    public ResponseEntity<Video> getVideoById(
            @PathVariable String videoId
    ) {
        return ResponseEntity.ok(videoService.findVideoById(videoId));
    }

    @PostMapping("/multipart-uploads")
    public ResponseEntity<StartVideoMultipartUploadResponse> startVideoMultipartUpload(
            @Valid @RequestBody StartVideoMultipartUploadRequest request
    ) {
        return ResponseEntity.ok(videoService.startVideoMultipartUpload(request));
    }

    @PostMapping("/multipart-uploads/{uploadId}/presigned-upload-urls")
    public ResponseEntity<UploadVideoPartResponse> uploadVideoPart(
            @PathVariable String uploadId,
            @Valid @RequestBody UploadVideoPartRequest request
    ) {
        return ResponseEntity.ok(videoService.uploadVideoPart(uploadId, request));
    }

    @PostMapping("/multipart-uploads/{uploadId}/complete")
    public ResponseEntity<Void> completeVideoMultipartUpload(
            @PathVariable String uploadId,
            @Valid @RequestBody FinishVideoMultipartUploadRequest request
    ) {
        videoService.completeVideoMultipartUpload(uploadId, request);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/multipart-uploads/{uploadId}/cancel")
    public ResponseEntity<Void> cancelVideoMultipartUpload(
            @PathVariable String uploadId,
            @Valid @RequestBody CancelVideoMultipartUploadRequest request
    ) {
        videoService.cancelVideoMultipartUpload(uploadId, request);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/{videoId}/thumbnail/generations")
    public ResponseEntity<Video> generateVideoThumbnail(
            @PathVariable String videoId,
            @RequestBody GenerateVideoThumbnailRequest request
    ) {
        return ResponseEntity.ok(videoService.generateVideoThumbnail(videoId, request));
    }
}
