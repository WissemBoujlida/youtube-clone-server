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
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.image.ImageGeneration;
import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.openai.OpenAiImageModel;
import org.springframework.ai.openai.OpenAiImageOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import static com.clone.youtube.video.VideoStatus.UPLOADING;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoService {
    private final VideoRepository videoRepository;

    private final S3 s3;

    private final OpenAiImageModel openaiImageModel;

    @Value("${awss3.public-bucket}")
    private String publicBucket;

    @Value("${awss3.private-bucket}")
    private String privateBucket;

    public UploadVideoResponse createVideo(
            UploadVideoRequest request
    ) {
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


    public Video findVideoById(
            String videoId
    ) {
        return videoRepository.findById(videoId)
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + videoId, null));
    }


    public StartVideoMultipartUploadResponse startVideoMultipartUpload(
            StartVideoMultipartUploadRequest request
    ) {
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

    public Video generateVideoThumbnail(
            String videoId,
            GenerateVideoThumbnailRequest request
    ) {

        OpenAiImageOptions options = openaiImageModel.getOptions();
        log.info(
                "openai model config: base url: {}\n model: {}\n api key: {}",
                options.getBaseUrl(), options.getModel(), options.getApiKey()
        );
        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new VideoNotFoundException("video not found with id: " + videoId, null));

        ImageGeneration response = openaiImageModel.call(new ImagePrompt(request.prompt())).getResult();

        if (response == null) {
            throw new IllegalArgumentException("response is null");
        }

        String base64 = response.getOutput().getB64Json();

        byte[] image = Base64.getDecoder().decode(base64);

        Path destination = Path.of(videoId + ".png");

        try {
            Path source = Files.write(destination, image);

            s3.uploadFile(new FileUploadRequest(
                    source,
                    publicBucket,
                    "streams/" + videoId + "/thumbnail.png",
                    "image/png",
                    source.toFile().length()
            ));
        } catch (IOException e) {
            log.error("failed to save image", e);
        } finally {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException e) {
                log.error("failed to delete image", e);
            }
        }

        return video;
    }

    private String generateS3Key(
            String fileName
    ) {
        return String.format("uploads/videos/%s-%s", UUID.randomUUID(), fileName);
    }

    private void validateVideoMultipartUpload(
            Video video,
            String uploadId
    ) {
        if (video.getStatus() != UPLOADING) {
            throw new VideoUploadException("cannot upload video with id: " + video.getId() + ". File already " + video.getStatus(), null);
        }

        if (!video.getUploadId().equals(uploadId)) {
            throw new VideoUploadException("Invalid upload id: " + uploadId, null);
        }
    }
}
