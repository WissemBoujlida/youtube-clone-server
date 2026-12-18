package com.clone.youtube.transcriber.config;

import com.k2fsa.sherpa.onnx.SileroVadModelConfig;
import com.k2fsa.sherpa.onnx.Vad;
import com.k2fsa.sherpa.onnx.VadModelConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Paths;

@Configuration
public class VadConfig {
    public static final int VAD_WINDOW_SIZE = 512; // 512 samples
    public static final int SAMPLE_RATE = 16000; // 16kHz

    // Voice Activity Detector (VAD): detects speech segments in a wave file, removes the silences
    @Bean
    public Vad vad() {
        String sileroVadModel = Paths.get("services/transcriber/models/silero-vad-onnx/silero_vad.onnx").toString();

        SileroVadModelConfig sileroVadModelConfig = SileroVadModelConfig.builder()
                .setModel(sileroVadModel)
                .setThreshold(0.5f)
                .setMinSilenceDuration(0.25f)
                .setMinSpeechDuration(0.5f)
                .setMaxSpeechDuration(0.5f)
                .setWindowSize(VAD_WINDOW_SIZE)
                .build();


        VadModelConfig vadModelConfig = VadModelConfig.builder()
                .setSileroVadModelConfig(sileroVadModelConfig)
                .setSampleRate(SAMPLE_RATE)
                .setNumThreads(1)
                .setProvider("cpu")
                .setDebug(false)
                .build();

        return new Vad(vadModelConfig);
    }
}
