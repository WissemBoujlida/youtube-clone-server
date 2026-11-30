package com.clone.youtube;

import com.clone.youtube.dto.FFprobeOutput;
import com.clone.youtube.exception.FFprobeException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public class FFprobe {
    private static final List<String> GLOBAL_ARGS = List.of(
            "-v", "error",
            "-of", "json",
            "-show_format",
            "-show_streams"
    );

    private static final int THREAD_JOIN_TIMEOUT = 5000;

    private static final int MAX_ERRORS_SIZE = 20;

    private static final Pattern URL_QUERY = Pattern.compile("(https?://[^\\s?]+)\\?[^\\s'\"]+");

    private static final ObjectMapper mapper = new ObjectMapper();

    private final String executable;

    public FFprobe() {
        this.executable = "ffprobe";
    }

    public FFprobe(String executable) {
        this.executable = executable;
    }

    public FFprobeOutput probe(
            List<String> args,
            Duration timeout
    ) {
        Objects.requireNonNull(args);
        Objects.requireNonNull(timeout);

        List<String> command = new ArrayList<>(1 + args.size() + GLOBAL_ARGS.size());

        command.add(executable);
        command.addAll(GLOBAL_ARGS);
        command.addAll(args);

        Process process = null;

        try {
            process = new ProcessBuilder(command).start();

            Process startedProcess = process;

            startedProcess.getOutputStream().close();

            Deque<String> errors = new ArrayDeque<>(MAX_ERRORS_SIZE);
            Thread stderrReader = Thread.ofVirtual()
                    .name("ffprobe-stderr")
                    .start(() -> readStderr(startedProcess.getErrorStream(), errors));


            List<String> output = new ArrayList<>();
            Thread stdoutReader = Thread.ofVirtual()
                    .name("ffprobe-stdout")
                    .start(() -> readStdout(startedProcess.getInputStream(), output));


            if (!startedProcess.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                terminate(startedProcess);

                stderrReader.join(THREAD_JOIN_TIMEOUT);
                stdoutReader.join(THREAD_JOIN_TIMEOUT);

                throw new FFprobeException(-1, "FFprobe timed out after " + timeout + ":\n" + formatErrors(errors), null);
            }

            stdoutReader.join(THREAD_JOIN_TIMEOUT);
            stderrReader.join(THREAD_JOIN_TIMEOUT);

            int exitCode = startedProcess.exitValue();
            if (exitCode != 0) {
                throw new FFprobeException(exitCode, "FFprobe exited with: " + exitCode + "\n" + formatErrors(errors), null);
            }

            return mapper.readValue(formatProbeOutput(output), FFprobeOutput.class);

        } catch (IOException e) {
            throw new FFprobeException(-1, "FFprobe failed: " + redact(e.getMessage()), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new FFprobeException(-1, "FFprobe interrupted: " + redact(e.getMessage()), e);
        } finally {
            if (process != null && process.isAlive()) {
                terminate(process);
            }
        }
    }

    private void readStdout(InputStream stdout, List<String> output) {
        try (BufferedReader stdoutReader = new BufferedReader(new InputStreamReader(stdout, StandardCharsets.UTF_8))) {
            String line;
            while ((line = stdoutReader.readLine()) != null) {
                synchronized (output) {
                    output.add(line);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private void readStderr(InputStream stderr, Deque<String> errors) {
        try (BufferedReader stderrReader = new BufferedReader(new InputStreamReader(stderr, StandardCharsets.UTF_8))) {
            String line;
            while ((line = stderrReader.readLine()) != null) {
                synchronized (errors) {
                    if (errors.size() == MAX_ERRORS_SIZE) {
                        errors.pollFirst();
                    }
                    errors.addLast(line);
                }
            }
        } catch (IOException ignored) {
        }
    }

    private String formatErrors(Deque<String> errors) {
        synchronized (errors) {
            return redact(String.join("\n", errors));
        }
    }

    private String formatProbeOutput(List<String> probeOutput) {
        synchronized (probeOutput) {
            return String.join("\n", probeOutput);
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

    private String redact(String s) {
        return s == null ? "" : URL_QUERY.matcher(s).replaceAll("$1?<redacted>");
    }

}
