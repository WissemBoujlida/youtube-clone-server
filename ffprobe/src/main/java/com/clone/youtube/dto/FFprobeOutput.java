package com.clone.youtube.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FFprobeOutput(
        List<FFprobeStream> streams,

        FFprobeFormat format
) {
    public boolean hasAudio() {
        return streams.stream().anyMatch(FFprobeStream::isAudio);
    }
}
