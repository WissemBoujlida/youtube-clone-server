package com.clone.youtube.transcoder;


import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Rendition {
    // -maxrate (1.5 x bitrate), and -bufsize (2 x -maxrate)

//    P144("144p", 144, 200, 300, 600, 64),
//
//    P240("240p", 240, 400, 600, 1200, 64),
//
//    P360("360p", 360, 800, 1200, 2400, 96),

    P480("480p", 480, 1400, 2100, 4200, 96),

    P720("720p", 720, 2800, 4200, 8400, 128);

//    P1080("1080p", 1080, 5000, 7500, 15000, 128),
//
//    P1440("1440p", 1440, 8000, 12000, 24000, 128),
//
//    P2160("2160p", 2160, 16000, 24000, 48000, 128);

    private final String name;

    private final int resolution;

    private final int videoBitrateKbps;

    private final int maxRateKbps;

    private final int bufSizeKbps;

    private final int audioBitrateKbps;
}
