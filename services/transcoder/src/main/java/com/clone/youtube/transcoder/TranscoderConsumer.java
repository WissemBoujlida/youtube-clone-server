package com.clone.youtube.transcoder;


import com.clone.youtube.S3;
import com.clone.youtube.transcoder.dto.event.VideoUploadedEventPayload;
import com.clone.youtube.transcoder.exception.TranscodingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
@Slf4j
public class TranscoderConsumer {
    private final TranscoderService transcoderService;

    private final S3 s3;


    @KafkaListener(topics = "video", groupId = "transcoder")
    public void consumeVideoUploadedEvent(VideoUploadedEventPayload payload) {
        log.info("consuming VideoUploadedEvent... Payload : {}", payload);

        Path destination = null;

        Path outDir = null;

        try {
            Path tmpDir = Files.createTempDirectory("videos");

            destination = tmpDir.resolve(payload.videoId());

            outDir = Files.createTempDirectory(tmpDir, payload.videoId());

            s3.download(payload.s3Key(), destination);

            transcoderService.transcode(destination, outDir);

            s3.uploadDirectory(outDir, "streams/" + payload.videoId());

        } catch (IOException e) {
            throw new TranscodingException("failed to transcode video with id: " + payload.videoId(), e);
        } finally {
            try {
                if (destination != null) {
                    Files.delete(destination);
                }

                if (outDir != null) {
                    Files.delete(outDir);
                }
            } catch (IOException ignored) {
            }
        }
    }
}
