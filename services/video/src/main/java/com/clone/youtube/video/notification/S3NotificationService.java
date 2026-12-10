package com.clone.youtube.video.notification;

import com.clone.youtube.dto.event.S3Event;
import com.clone.youtube.exception.S3BearerAuthenticationException;
import com.clone.youtube.video.Video;
import com.clone.youtube.video.VideoProducer;
import com.clone.youtube.video.VideoRepository;
import com.clone.youtube.video.dto.event.VideoUploadedEventPayload;
import com.clone.youtube.video.exception.VideoNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
@RequiredArgsConstructor
@Slf4j
public class S3NotificationService {
    private final VideoProducer videoProducer;

    private final VideoRepository videoRepository;

    @Value("${awss3.webhook-auth-token}")
    private String webhookAuthToken;

    public void consumeObjectCreatedPutEvent(String authorization, S3Event event) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new S3BearerAuthenticationException("Missing or invalid Bearer Token", null);
        }

        String token = authorization.substring(7);

        if (!MessageDigest.isEqual(
                webhookAuthToken.getBytes(StandardCharsets.UTF_8),
                token.getBytes(StandardCharsets.UTF_8))
        ) {
            throw new S3BearerAuthenticationException("Missing or invalid Bearer Token", null);
        }

        for (S3Event.S3EventRecord record : event.records()) {
            String bucket = record.s3().bucket().name();
            String key = URLDecoder.decode(record.s3().object().key(), StandardCharsets.UTF_8);


            Video video = videoRepository.findByS3KeyAndS3Bucket(key, bucket)
                    .orElseThrow(() -> new VideoNotFoundException("video not found with key: " + key + " in bucket: " + bucket, null));

            videoProducer.publishVideoUploadedEvent(
                    VideoUploadedEventPayload.builder()
                            .videoId(video.getId())
                            .s3Bucket(bucket)
                            .s3Key(key)
                            .contentType(record.s3().object().contentType())
                            .size(record.s3().object().size())
                            .eTag(record.s3().object().eTag())
                            .build()
            );
        }
    }
}
