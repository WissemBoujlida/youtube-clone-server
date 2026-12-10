package com.clone.youtube;

public record S3Config(
        String host,

        String accessKey,

        String secretKey,

        String region,

        String publicBucket,

        String privateBucket,

        Long signatureDuration,

        Long maxFileSize,

        Long maxPartSize
) {
}
