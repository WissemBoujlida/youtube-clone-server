package com.clone.youtube.transcriber.config;

import com.k2fsa.sherpa.onnx.OfflineModelConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class AsrConfig {
    // Automatic Speech Recognition (ASR): speech to text
    @Bean
    public OfflineRecognizer asr() {
        Path modelDir = Paths.get("services/transcriber/models/whisper-base-onnx");

        String encoder = modelDir.resolve("base-encoder.int8.onnx").toString();
        String decoder = modelDir.resolve("base-decoder.int8.onnx").toString();
        String tokens = modelDir.resolve("base-tokens.txt").toString();

        OfflineWhisperModelConfig whisperModel = OfflineWhisperModelConfig.builder()
                .setEncoder(encoder)
                .setDecoder(decoder)
                .setEnableSegmentTimestamps(true)
                .build();

        OfflineModelConfig modelConfig =
                OfflineModelConfig.builder()
                        .setWhisper(whisperModel)
                        .setTokens(tokens)
                        .setModelType("whisper")
                        .setProvider("cpu")
                        .setNumThreads(2)
                        .setDebug(false)
                        .build();

        OfflineRecognizerConfig config =
                OfflineRecognizerConfig.builder()
                        .setOfflineModelConfig(modelConfig)
                        .setDecodingMethod("greedy_search")
                        .build();

        return new OfflineRecognizer(config);
    }
}
