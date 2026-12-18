package com.clone.youtube.transcriber;

import com.clone.youtube.transcriber.exception.FileWritingException;
import com.clone.youtube.transcriber.exception.UnsupportedSampleRateException;
import com.clone.youtube.transcriber.exception.WavNotFoundException;
import com.k2fsa.sherpa.onnx.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.clone.youtube.transcriber.config.VadConfig.SAMPLE_RATE;
import static com.clone.youtube.transcriber.config.VadConfig.VAD_WINDOW_SIZE;

@Slf4j
@Service
@RequiredArgsConstructor
public class TranscriberService {
    private final OfflineRecognizer asr;
    private final Vad vad;

    public void generateSubtitles(Path wav, Path target) {
        try {
            if (!wav.toFile().exists()) {
                throw new WavNotFoundException("No such wav file: " + wav, null);
            }

            WaveReader reader = new WaveReader(wav.toString());

            if (reader.getSampleRate() != SAMPLE_RATE) {
                throw new UnsupportedSampleRateException("Wav must be 16 kHz", null);
            }

            float[] samples = reader.getSamples();
            int numSamples = samples.length;
            int numIter = numSamples / VAD_WINDOW_SIZE;

            List<SpeechSegment> segments = new ArrayList<>();
            for (int i = 0; i < numIter; i++) {
                int start = i * VAD_WINDOW_SIZE;
                int end = start + VAD_WINDOW_SIZE;

                float[] chunk = Arrays.copyOfRange(samples, start, end);
                vad.acceptWaveform(chunk);

                if (vad.isSpeechDetected()) {
                    while (!vad.empty()) {
                        segments.add(vad.front());
                        vad.pop();
                    }
                }
            }

            vad.flush();
            while (!vad.empty()) {
                segments.add(vad.front());
                vad.pop();
            }

            // WebVTT structure: https://developer.mozilla.org/en-US/docs/Web/API/WebVTT_API/Web_Video_Text_Tracks_Format
            try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {

                // WebVTT Header
                writer.write("WEBVTT\n\n");

                for (int i = 1; i < segments.size(); i++) {
                    SpeechSegment segment = segments.get(i);

                    float[] segmentSamples = segment.getSamples();

                    OfflineStream stream = asr.createStream();
                    String text;
                    try {
                        stream.acceptWaveform(segmentSamples, SAMPLE_RATE);
                        asr.decode(stream);
                        text = asr.getResult(stream).getText();
                    } finally {
                        stream.release();
                    }

                    if (text.isEmpty() || text.equals(".")) {
                        continue;
                    }

                    // segment starting time
                    long startTime = (segment.getStart() * 1000) / SAMPLE_RATE;
                    // segment ending time
                    long endTime = ((segment.getStart() + segmentSamples.length) * 1000) / SAMPLE_RATE;

                    // write cue
                    writer.write(String.valueOf(i));
                    writer.newLine();
                    writer.write(formatCueTiming(startTime) + " --> " + formatCueTiming(endTime));
                    writer.newLine();
                    writer.write(text);
                    writer.newLine();
                    writer.newLine();
                }

            } catch (IOException e) {
                throw new FileWritingException("could not write to file: " + target, e);
            }

        } finally {
            asr.release();
            vad.release();
        }
    }

    private String formatCueTiming(long timingMs) {
        long hours = timingMs / 3600000;
        long minutes = (timingMs % 3600000) / 60000;
        long seconds = (timingMs % 60000) / 1000;
        long millis = timingMs % 1000;

        return String.format("%02d:%02d:%02d.%03d", hours, minutes, seconds, millis);
    }
}
