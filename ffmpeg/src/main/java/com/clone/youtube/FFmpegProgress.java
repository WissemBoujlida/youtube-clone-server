package com.clone.youtube;

import java.time.Duration;

public record FFmpegProgress(
        Duration outTime,

        boolean finished
) {
}
