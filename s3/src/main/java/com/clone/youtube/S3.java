package com.clone.youtube;

import com.clone.youtube.dto.request.*;
import com.clone.youtube.dto.response.GeneratePresignedPartUploadUrlResponse;
import com.clone.youtube.dto.response.GeneratePresignedUploadUrlResponse;
import com.clone.youtube.dto.response.StartMultipartUploadResponse;
import com.clone.youtube.exception.S3FileDownloadException;
import com.clone.youtube.exception.S3FileUploadException;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedUploadPartRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.UploadPartPresignRequest;
import software.amazon.awssdk.transfer.s3.S3TransferManager;
import software.amazon.awssdk.transfer.s3.model.DownloadFileRequest;
import software.amazon.awssdk.transfer.s3.model.UploadDirectoryRequest;
import software.amazon.awssdk.transfer.s3.model.UploadFileRequest;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;

public class S3 {

    private final S3Client client;

    private final S3Presigner presigner;

    private final S3AsyncClient asyncClient;

    private final S3TransferManager transferManager;

    private final String privateBucket;

    private final String publicBucket;

    private final Long maxFileSize;

    private final Long maxPartSize;

    private final Long signatureDuration;

    public S3(S3Config config) {
        client = S3Client.builder()
                .endpointOverride(URI.create(config.host()))
                .region(Region.of(config.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.accessKey(), config.secretKey())
                ))
                .forcePathStyle(true)
                .build();

        presigner = S3Presigner.builder()
                .endpointOverride(URI.create(config.host()))
                .region(Region.of(config.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.accessKey(), config.secretKey())
                ))
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .build()
                )
                .build();

        asyncClient = S3AsyncClient.builder()
                .endpointOverride(URI.create(config.host()))
                .region(Region.of(config.region()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(config.accessKey(), config.secretKey())
                ))
                .forcePathStyle(true)
                .multipartEnabled(true)
                .build();

        transferManager = S3TransferManager.builder()
                .s3Client(asyncClient)
                .build();

        privateBucket = config.privateBucket();

        publicBucket = config.publicBucket();

        maxFileSize = config.maxFileSize();

        maxPartSize = config.maxPartSize();

        signatureDuration = config.signatureDuration();
    }

    public void download(String key, Path destination) {
        try {
            transferManager.downloadFile(DownloadFileRequest.builder()
                            .getObjectRequest(GetObjectRequest.builder()
                                    .bucket(publicBucket)
                                    .key(key)
                                    .build())
                            .destination(destination)
                            .build())
                    .completionFuture().join();
        } catch (Exception e) {
            throw new S3FileDownloadException("download failed: S3 key: " + key + " :: destination: " + destination, e);
        }
    }

    public void uploadDirectory(Path dir, String s3Target) {
        try {
            transferManager.uploadDirectory(UploadDirectoryRequest.builder()
                            .source(dir)
                            .bucket(publicBucket)
                            .s3Prefix(s3Target)
                            .build())
                    .completionFuture()
                    .join();

        } catch (Exception e) {
            throw new S3FileUploadException("directory upload failed: S3 bucket: " + publicBucket + " :: source: dir", e);
        }
    }

    public void uploadFile(FileUploadRequest request) {
        try {
            transferManager.uploadFile(UploadFileRequest.builder()
                            .source(request.source())
                            .putObjectRequest(
                                    PutObjectRequest.builder()
                                            .bucket(request.bucket())
                                            .key(request.key())
                                            .contentType(request.contentType())
                                            .contentLength(request.contentLength())
                                            .build())
                            .build())
                    .completionFuture()
                    .join();
        } catch (Exception e) {
            throw new S3FileUploadException(
                    "file upload failed: source: " + request.source()
                            + " :: destination: " + request.bucket() + request.key(), e
            );
        }
    }

    public GeneratePresignedUploadUrlResponse generatePresignedUploadUrl(
            GeneratePresignedUploadUrlRequest request
    ) {
        if (request.fileSize() > maxFileSize) {
            throw new S3FileUploadException("File size is too large", null);
        }

        PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                .bucket(request.s3Bucket())
                .key(request.s3Key())
                .contentType(request.contentType())
                .contentLength(request.fileSize())
                .build();

        PutObjectPresignRequest putObjectPresignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(signatureDuration))
                .putObjectRequest(putObjectRequest)
                .build();

        PresignedPutObjectRequest presignedPutObjectRequest = presigner.presignPutObject(putObjectPresignRequest);

        return new GeneratePresignedUploadUrlResponse(
                presignedPutObjectRequest.url().toExternalForm(),
                presignedPutObjectRequest.expiration()
        );
    }

    public StartMultipartUploadResponse startMultipartUpload(
            StartMultipartUploadRequest request
    ) {
        CreateMultipartUploadResponse response = client.createMultipartUpload(CreateMultipartUploadRequest.builder()
                .bucket(request.s3Bucket())
                .key(request.s3Key())
                .contentType(request.contentType())
                .build());

        return new StartMultipartUploadResponse(
                response.uploadId()
        );
    }

    public GeneratePresignedPartUploadUrlResponse generatePresignedPartUploadUrl(
            String uploadId,
            GeneratePresignedPartUploadUrlRequest request
    ) {
        if (request.partSize() > maxPartSize) {
            throw new S3FileUploadException("Part size is too large", null);
        }

        UploadPartRequest uploadPartRequest = UploadPartRequest.builder()
                .bucket(request.s3Bucket())
                .key(request.s3Key())
                .uploadId(uploadId)
                .partNumber(request.partNumber())
                .contentLength(request.partSize())
                .build();

        UploadPartPresignRequest uploadPartPresignRequest = UploadPartPresignRequest.builder()
                .signatureDuration(Duration.ofMinutes(signatureDuration))
                .uploadPartRequest(uploadPartRequest)
                .build();

        PresignedUploadPartRequest presignedUploadPartRequest = presigner.presignUploadPart(uploadPartPresignRequest);

        return new GeneratePresignedPartUploadUrlResponse(
                presignedUploadPartRequest.url().toExternalForm(),
                presignedUploadPartRequest.expiration()
        );
    }

    public void finishMultipartUpload(
            String uploadId,
            FinishMultipartUploadRequest request
    ) {
        List<CompletedPart> completedParts = request.parts()
                .stream()
                .map((part) -> CompletedPart.builder()
                        .partNumber(part.partNumber())
                        .eTag(part.eTag())
                        .build())
                .sorted(Comparator.comparingInt(CompletedPart::partNumber))
                .toList();

        client.completeMultipartUpload(
                CompleteMultipartUploadRequest.builder()
                        .uploadId(uploadId)
                        .bucket(request.s3Bucket())
                        .key(request.s3Key())
                        .multipartUpload(CompletedMultipartUpload.builder().parts(completedParts).build())
                        .build());
    }

    public void cancelMultipartUpload(
            String uploadId,
            CancelMultipartUploadRequest request
    ) {
        client.abortMultipartUpload(
                AbortMultipartUploadRequest.builder()
                        .uploadId(uploadId)
                        .bucket(request.s3Bucket())
                        .key(request.s3Key())
                        .build()
        );
    }
}
