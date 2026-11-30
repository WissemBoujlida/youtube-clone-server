package com.clone.youtube.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record FFprobeFormat(
        String filename,

        Integer nbStreams,

        String formatName,

        String formatLongName,

        String startTime,

        String duration,

        String size,

        String bitRate
) {
}
