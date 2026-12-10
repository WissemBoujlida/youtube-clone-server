package com.clone.youtube.video;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VideoRepository extends JpaRepository<Video, String> {
    Optional<Video> findByS3KeyAndS3Bucket(String s3Key, String s3Bucket);
}
