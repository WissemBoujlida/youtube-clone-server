package com.clone.youtube.video.notification;

import com.clone.youtube.dto.event.S3Event;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Slf4j
public class S3NotificationController {
    private final S3NotificationService s3NotificationService;

    @PostMapping("/webhooks/s3")
    public ResponseEntity<Void> consumeObjectCreatedPutEvent(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @RequestBody S3Event event
    ) {
        s3NotificationService.consumeObjectCreatedPutEvent(authorization, event);

        return ResponseEntity.accepted().build();
    }
}
