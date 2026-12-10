package com.clone.youtube.video;

import com.clone.youtube.video.dto.event.VideoUploadedEventPayload;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VideoProducer {
    private final KafkaTemplate<String, VideoUploadedEventPayload> kafkaTemplate;

    public void publishVideoUploadedEvent(VideoUploadedEventPayload videoUploadedEventPayload) {
        Message<VideoUploadedEventPayload> message = MessageBuilder
                .withPayload(videoUploadedEventPayload)
                .setHeader(KafkaHeaders.TOPIC, "video")
                .build();

        kafkaTemplate.send(message);
    }
}
