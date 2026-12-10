package com.clone.youtube.video;

import com.clone.youtube.S3;
import com.clone.youtube.dto.request.*;
import com.clone.youtube.dto.response.GeneratePresignedPartUploadUrlResponse;
import com.clone.youtube.dto.response.GeneratePresignedUploadUrlResponse;
import com.clone.youtube.dto.response.StartMultipartUploadResponse;
import com.clone.youtube.video.dto.request.*;
import com.clone.youtube.video.dto.response.StartVideoMultipartUploadResponse;
import com.clone.youtube.video.dto.response.UploadVideoPartResponse;
import com.clone.youtube.video.dto.response.UploadVideoResponse;
import com.clone.youtube.video.exception.VideoNotFoundException;
import com.clone.youtube.video.exception.VideoUploadException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

import static com.clone.youtube.video.VideoStatus.UPLOADING;

@Service
@RequiredArgsConstructor
public class VideoService {
    private final VideoRepository videoRepository;

    private final S3 s3;

    @Value("${awss3.public-bucket}")
    private String publicBucket;

    @Value("${awss3.private-bucket}")
    private String privateBucket;

    public UploadVideoResponse createVideo(UploadVideoRequest request) {
        String s3Key = generateS3Key(request.filename());

        Video video = videoRepository.save(Video.builder()
                .title(request.title())
                .description(request.description())
                .contentType(request.contentType())
                .size(request.size())
                .s3Key(s3Key)
                .s3Bucket(publicBucket)
                .build());

        GeneratePresignedUploadUrlResponse response = s3.generatePresignedUploadUrl(
                new GeneratePresignedUploadUrlRequest(s3Key, publicBucket, request.contentType(), request.size())
        );

        return UploadVideoResponse.builder()
                .videoId(video.getId())
                .uploadUrl(response.uploadUrl())
                .expiresAt(response.expiresAt())
                .build();
    }


    public Video findVideoById(String videoId) {
        return videoRepository.findById(videoId)
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + videoId, null));
    }


    public StartVideoMultipartUploadResponse startVideoMultipartUpload(StartVideoMultipartUploadRequest request) {
        String s3Key = generateS3Key(request.filename());

        StartMultipartUploadResponse response = s3.startMultipartUpload(new StartMultipartUploadRequest(
                publicBucket,
                s3Key,
                request.contentType()
        ));

        Video video = videoRepository.save(Video.builder()
                .title(request.title())
                .description(request.description())
                .size(request.fileSize())
                .contentType(request.contentType())
                .s3Key(s3Key)
                .s3Bucket(publicBucket)
                .uploadId(response.uploadId())
                .build());

        return StartVideoMultipartUploadResponse.builder()
                .uploadId(response.uploadId())
                .videoId(video.getId())
                .build();
    }

    public UploadVideoPartResponse uploadVideoPart(
            String uploadId,
            UploadVideoPartRequest request
    ) {
        Video video = videoRepository.findById(request.videoId())
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + request.videoId(), null));

        validateVideoMultipartUpload(video, uploadId);

        GeneratePresignedPartUploadUrlResponse response = s3.generatePresignedPartUploadUrl(
                uploadId,
                new GeneratePresignedPartUploadUrlRequest(
                        video.getS3Bucket(),
                        video.getS3Key(),
                        request.partNumber(),
                        request.partSize()
                ));

        return UploadVideoPartResponse.builder()
                .partUploadUrl(response.partUploadUrl())
                .expiresAt(response.expiresAt())
                .build();
    }

    public void completeVideoMultipartUpload(
            String uploadId,
            FinishVideoMultipartUploadRequest request
    ) {
        Video video = videoRepository.findById(request.videoId())
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + request.videoId(), null));

        validateVideoMultipartUpload(video, uploadId);

        s3.finishMultipartUpload(
                uploadId,
                new FinishMultipartUploadRequest(video.getS3Bucket(), video.getS3Key(), request.parts())
        );
    }

    public void cancelVideoMultipartUpload(
            String uploadId,
            CancelVideoMultipartUploadRequest request
    ) {

        Video video = videoRepository.findById(request.videoId())
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + request.videoId(), null));

        validateVideoMultipartUpload(video, uploadId);

        s3.cancelMultipartUpload(
                uploadId,
                new CancelMultipartUploadRequest(video.getS3Bucket(), video.getS3Key())
        );

    }

    private String generateS3Key(String fileName) {
        return String.format("uploads/videos/%s-%s", UUID.randomUUID(), fileName);
    }

    private void validateVideoMultipartUpload(Video video, String uploadId) {
        if (video.getStatus() != UPLOADING) {
            throw new VideoUploadException("cannot upload video with id: " + video.getId() + ". File already " + video.getStatus(), null);
        }

        if (!video.getUploadId().equals(uploadId)) {
            throw new VideoUploadException("Invalid upload id: " + uploadId, null);
        }
    }
}
