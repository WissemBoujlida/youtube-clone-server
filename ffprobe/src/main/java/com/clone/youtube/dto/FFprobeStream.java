package com.clone.youtube.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record FFprobeStream(
        Integer index,

        String codecName,

        String codecLongName,

        String profile,

        String codecType,

        String codecTagString,

        String codecTag,

        String mimeCodecString,

        String id,

        String rFrameRate,

        String avgFrameRate,

        String timeBase,

        Long startPts,

        String startTime,

        Long durationTs,

        String duration,

        String bitRate,

        String nbFrames,

        // Video
        Integer width,

        Integer height,

        Integer codedWidth,

        Integer codedHeight,

        Integer hasBFrames,

        String sampleAspectRatio,

        String displayAspectRatio,

        String pixFmt,

        String colorRange,

        String colorSpace,

        String colorTransfer,

        String colorPrimaries,

        // Audio
        String sampleFmt,

        String sampleRate,

        Integer channels,

        String channelLayout,

        Integer bitsPerSample,

        Integer initialPadding,

        Integer seekPreroll
) {
    public boolean isVideo() {
        return "video".equals(codecType);
    }

    public boolean isAudio() {
        return "audio".equals(codecType);
    }
}
