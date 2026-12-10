package com.clone.youtube.transcoder;

import com.clone.youtube.FFmpeg;
import com.clone.youtube.FFprobe;
import com.clone.youtube.dto.FFprobeOutput;
import com.clone.youtube.dto.FFprobeStream;
import com.clone.youtube.transcoder.exception.TranscodingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

@Service
@Slf4j
public class TranscoderService {
    private final FFmpeg ffmpeg = new FFmpeg();

    private final FFprobe ffprobe = new FFprobe();

    public void transcode(Path videoPath, Path outDir) {
        List<String> args = new ArrayList<>();

        FFprobeOutput probeOutput = ffprobe.probe(List.of(
                        videoPath.toString()
                ),
                Duration.ofSeconds(5));

        int videoResolution = probeOutput.streams().stream()
                .filter(FFprobeStream::isVideo)
                .findFirst()
                .orElseThrow(() -> new TranscodingException("failed to probe video resolution", null))
                .height();

        List<Rendition> renditions = Arrays.stream(Rendition.values())
                .filter(rendition -> rendition.getResolution() <= videoResolution)
                .toList();

        // video filter graph
        List<String> filters = new ArrayList<>();

        // decode ONCE, duplicate the video into 6 branches (one per rendition(resolution/bitrate))
        // "[0:v]split=6[s144][s240][s360][s480][s720][s1080]"
        filters.add(String.format("[0:v]split=%d%s",
                renditions.size(),
                String.join("", renditions.stream()
                        .map(rendition -> String.format("[s%d]", rendition.getResolution()))
                        .toList()))
        );

        // branch 1: height 144, width auto (scale= -2 = keep aspect ratio, force width even number)
        // "[s144]scale=-2:144[v144]"
        // ...
        filters.addAll(renditions.stream()
                .map(rendition -> String.format("[s%d]scale=-2:%d[v%d]",
                        rendition.getResolution(),
                        rendition.getResolution(),
                        rendition.getResolution()))
                .toList());

        args.addAll(List.of(
                "-i", videoPath.toString(),
                "-filter_complex", String.join(";", filters)
        ));

        // " -map "[v144]" "    // output video stream 0 = 144p branch
        // " -map "[v240]" "    // output video stream 1 = 240p branch
        // ...
        renditions.forEach(rendition -> {
            args.add("-map");
            args.add(String.format("[v%d]", rendition.getResolution()));
        });


        if (probeOutput.hasAudio()) {
            // each rendition needs its own audio copy
            // "-map 0:a:0"     // audio stream 0 = first audio track of the input video, for the 144p rendition
            // "-map 0:a:0"     // audio stream 1 = same track again, for the 240p rendition
            // ...
            renditions.forEach(rendition -> {
                args.add("-map");
                args.add("0:a:0");
            });
        }

        args.addAll(List.of(
                        "-c:v", "libx264",                    // encode video as H.264
                        "-preset", "veryfast",                          // veryfast encode
                        "-profile:v", "main",                           // H.264 "main" profile
                        "-pix_fmt", "yuv420p",                          // required for playback in most browsers, iOS and TVs
                        "-sc_threshold", "0",                           // disable scene-cut keyframes so keyframes only appear where WE force them
                        "-force_key_frames", "expr:gte(t,n_forced*6)"   // force a keyframe every 6 s: segments start on keyframes and line up across all renditions (needed for proper quality switching)
                )
        );

        // video bitrate
        // "-b:v:0 200k   -maxrate:v:0 214k   -bufsize:v:0 400k"
        for (int index = 0; index < renditions.size(); index++) {
            Rendition rendition = renditions.get(index);
            args.addAll(List.of(
                    "-b:v:" + index, rendition.getVideoBitrateKbps() + "k",
                    "-maxrate:v:" + index, rendition.getMaxRateKbps() + "k",
                    "-bufsize:v:" + index, rendition.getBufSizeKbps() + "k"
            ));
        }

        if (probeOutput.hasAudio()) {
            args.addAll(List.of(
                    "-c:a", "aac",      // encode audio as AAC
                    "-ar", "48000",     // 48 kHz sample rate
                    "-ac", "2"          // downmix to stereo
            ));

            // audio bitrate
            //-b:a:0 64K
            for (int index = 0; index < renditions.size(); index++) {
                Rendition rendition = renditions.get(index);

                args.addAll(List.of(
                        "-b:a:" + index, rendition.getAudioBitrateKbps() + "k"
                ));
            }
        }

        // group each video stream with its audio stream and names the group
        // "v:0,a:0,name:144p v:1,a:1,name:240p ..."

        boolean hasAudio = probeOutput.hasAudio();

        List<String> streamMap = IntStream.range(0, renditions.size())
                .mapToObj(index -> hasAudio ?
                        String.format("v:%d,a:%d,name:%s", index, index, renditions.get(index).getName())
                        : String.format("v:%d,name:%s", index, renditions.get(index).getName())
                )
                .toList();

        args.addAll(List.of(
                "-f", "hls",                                                                     // use HLS
                "-hls_time", "6",                                                                          // segment length = 6s (= -force_key_frames)
                "-hls_playlist_type", "vod",                                                               // playlist is complete (#EXT-X-ENDLIST)
                "-hls_flags", "independent_segments",                                                      // each segment can be decoded on its own (helps with rendition switching)
                "-hls_segment_type", "fmp4",                                                               // use fragmented MP4 (CMAF) instead of MPEG-TS
                "-hls_fmp4_init_filename", "init.mp4",                                                     // name of the init segment (codec headers); ffmpeg adds the variant number: init_0.mp4, init_1.mp4...
                "-hls_segment_filename", Paths.get(outDir.toString(), "%v/seg_%d.m4s").toString(),  // segment path: %v = rendition (144p...), %d = segment number
                "-master_pl_name", "master.m3u8",                                                          // write manifest file
                "-var_stream_map", String.join(" ", streamMap),                                    // map video stream to its audio stream
                Paths.get(outDir.toString(), "%v/index.m3u8").toString()                            // output path of each rendition's playlist (%v = rendition (144p, 240p, ...))
        ));

        log.info("FFmpeg command: {}", String.join("\n", args));

        ffmpeg.run(
                args,
                Duration.ofMinutes(5),
                progress -> {
                    log.info("out time: {} :: finished: {}", progress.outTime(), progress.finished());
                }
        );
    }
}
