package com.clone.youtube;

import com.clone.youtube.exception.FFmpegException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class FFmpeg {
    private static final List<String> GLOBAL_ARGS = List.of(
            "-hide_banner",
            "-nostdin",
            "-nostats",
            "-loglevel", "error",
            "-progress", "pipe:1",
            "-y"
    );

    private static final int THREAD_JOIN_TIMEOUT = 5000;

    private static final int MAX_ERRORS_SIZE = 20;

    private static final Pattern URL_QUERY = Pattern.compile("(https?://[^\\s?]+)\\?[^\\s'\"]+");

    private final String executable;

    public FFmpeg() {
        this.executable = "ffmpeg";
    }

    public FFmpeg(String executable) {
        this.executable = executable;
    }

    /**
     * <pre>
     * try {
     *      start the FFmpeg process
     *
     *      read stderr
     *
     *      read stdout, parse progress
     *
     *      if process timed out: throw exception
     *
     *      if onProgress callback failed: throw exception
     *
     *      if process exit code != 0: throw exception with error = stderr
     * }
     * catch (IOException) {throw exception} // IOException thrown by process.start(), process.getErrorStream(), process.getInputStream()
     *
     * catch (InterruptedException) {throw exception} // InterruptedException thrown by process.waitFor()
     *
     * finally terminate(process)
     * </pre>
     */
    public void run(
            List<String> args,
            Duration timeout,
            Consumer<FFmpegProgress> onProgress
    ) {
        Objects.requireNonNull(args);
        Objects.requireNonNull(timeout);
        Objects.requireNonNull(onProgress);

        List<String> command = new ArrayList<>(1 + GLOBAL_ARGS.size() + args.size());

        command.add(executable);
        command.addAll(GLOBAL_ARGS);
        command.addAll(args);

        Process process = null;

        try {
            process = new ProcessBuilder(command).start();

            Process startedProcess = process;

            startedProcess.getOutputStream().close();

            Deque<String> errors = new ArrayDeque<>(MAX_ERRORS_SIZE);

            // read stderr
            Thread stderrReader = Thread.ofVirtual()
                    .name("ffmpeg-stderr")
                    .start(() -> readStderr(startedProcess.getErrorStream(), errors));


            AtomicReference<Throwable> onProgressError = new AtomicReference<>();

            // read stdout, parse progress
            Thread progressReader = Thread.ofVirtual()
                    .name("ffmpeg-progress")
                    .start(() -> readProgress(startedProcess.getInputStream(),
                            progress -> {
                                if (onProgressError.get() != null) return;

                                try {
                                    onProgress.accept(progress);
                                } catch (Throwable throwable) {
                                    onProgressError.compareAndSet(null, throwable);
                                    terminate(startedProcess);
                                }
                            }
                    ));

            // timeout
            if (!startedProcess.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                terminate(startedProcess);

                stderrReader.join(THREAD_JOIN_TIMEOUT);
                progressReader.join(THREAD_JOIN_TIMEOUT);

                Throwable error = onProgressError.get();
                if (error != null) throw new FFmpegException(-1, "FFmpeg progress callback failed", error);

                throw new FFmpegException(-1, "FFmpeg timed out after " + timeout + ":\n" + formatErrors(errors), null);
            }

            stderrReader.join(THREAD_JOIN_TIMEOUT);
            progressReader.join(THREAD_JOIN_TIMEOUT);

            Throwable error = onProgressError.get();
            if (error != null) throw new FFmpegException(-1, "FFmpeg progress callback failed", error);


            int exitCode = startedProcess.exitValue();
            if (exitCode != 0) {
                throw new FFmpegException(exitCode, "FFmpeg exited with: " + exitCode + "\n" + formatErrors(errors), null);
            }

        } catch (IOException e) {
            throw new FFmpegException(-1, "FFmpeg start failed: " + redact(e.getMessage()), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FFmpegException(-1, "FFmpeg interrupted: " + redact(e.getMessage()), e);
        } finally {
            if (process != null && process.isAlive()) {
                terminate(process);
            }
        }
    }

    private void readStderr(InputStream stderr, Deque<String> errors) {
        try (BufferedReader stderrReader = new BufferedReader(new InputStreamReader(stderr, StandardCharsets.UTF_8))) {
            String line;

            while ((line = stderrReader.readLine()) != null) { // IOException
                synchronized (errors) {
                    if (errors.size() == MAX_ERRORS_SIZE) {
                        errors.pollFirst();
                    }
                    errors.addLast(line);
                }

            }
        } catch (IOException ignored) {
            // stream closed because the process ended or was terminated
        }
    }

    private void readProgress(InputStream stdout, Consumer<FFmpegProgress> onProgress) {
        try (BufferedReader stdoutReader = new BufferedReader(new InputStreamReader(stdout, StandardCharsets.UTF_8))) {
            long outTimeUs = 0L;

            String line;

            while ((line = stdoutReader.readLine()) != null) {

                int eq = line.indexOf('=');

                if (eq <= 0) {
                    continue;
                }

                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();

                switch (key) {
                    case "out_time_us" -> {
                        try {
                            outTimeUs = Math.max(0L, Long.parseLong(value));
                        } catch (NumberFormatException ignored) {
                            // FFmpeg prints "N/A" before the first packet is written
                        }
                    }
                    case "progress" -> {
                        boolean finished = value.equals("end");
                        onProgress.accept(new FFmpegProgress(Duration.ofNanos(outTimeUs * 1000), finished));
                    }
                    default -> {
                    }
                }
            }
        } catch (IOException ignored) {
            // Stream closed because the process ended or was terminated
        }
    }

    private String formatErrors(Deque<String> errors) {
        synchronized (errors) {
            return redact(String.join("\n", errors));
        }
    }

    private void terminate(Process process) {
        boolean interrupted = false;

        process.descendants().forEach(ProcessHandle::destroy);
        process.destroy(); // SIGTERM
        try {
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                forceKill(process);
            }
        } catch (InterruptedException e) {
            forceKill(process);

            interrupted = true;
        }

        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void forceKill(Process process) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
        process.destroyForcibly();
    }

    /**
     * Strips presigned URL query params (?X-Amz-...) to
     * prevent secrets from leaking into logs/exceptions
     */
    private String redact(String s) {
        return s == null ? "" : URL_QUERY.matcher(s).replaceAll("$1?<redacted>");
    }
}
