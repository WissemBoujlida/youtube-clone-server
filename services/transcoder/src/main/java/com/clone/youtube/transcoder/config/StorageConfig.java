package com.clone.youtube.transcoder.config;

import com.clone.youtube.S3;
import com.clone.youtube.S3Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {
    @Value("${awss3.host}")
    private String host;

    @Value("${awss3.access-key}")
    private String accessKey;

    @Value("${awss3.secret-key}")
    private String secretKey;

    @Value("${awss3.region}")
    private String region;

    @Value("${awss3.public-bucket}")
    private String publicBucket;

    @Value("${awss3.private-bucket}")
    private String privateBucket;

    @Value("${awss3.presign-signature-duration}")
    private Long signatureDuration;

    @Value("${awss3.max-file-size}")
    private Long maxFileSize;
    
    @Value("${awss3.max-part-size}")
    private Long maxPartSize;

    @Bean
    public S3 s3() {
        return new S3(new S3Config(
                host,
                accessKey,
                secretKey,
                region,
                publicBucket,
                privateBucket,
                signatureDuration,
                maxFileSize,
                maxPartSize
        ));
    }
}
