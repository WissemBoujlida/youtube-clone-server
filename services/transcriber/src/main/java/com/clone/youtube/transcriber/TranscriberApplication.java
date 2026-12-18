package com.clone.youtube.transcriber;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBootApplication
public class TranscriberApplication {

    public static void main(String[] args) {
        SpringApplication.run(TranscriberApplication.class, args);
    }


    @Bean
    public CommandLineRunner commandLineRunner(
            TranscriberService transcriberService
    ) {
        return args -> {
            Path modelDir = Paths.get("services/transcriber/models/whisper-base-onnx");
            Path waveFilename = modelDir.resolve("test_wavs/obama.wav");

            transcriberService.generateSubtitles(
                    waveFilename,
                    Path.of("services/transcriber/models/whisper-base-onnx/test_wavs/subtitles.vtt")
            );
        };
    }
}
