package com.example.backend;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Service;

@Service
public class CodeRunner {

    private static final int MAX_OUTPUT = 10_000;
    private final Semaphore slots = new Semaphore(2);

    public RunResult run(String code, String input) throws IOException, InterruptedException {
        if (!slots.tryAcquire()) {
            return new RunResult("Server is busy. Try again.", -1);
        }

        String name = "runner-" + UUID.randomUUID();
        Path dir = null;
        try {
            dir = Files.createTempDirectory("battle");
            Path source = dir.resolve("Main.java");
            Files.writeString(source, code);

            // The container runs as an unprivileged UID. Make only this temporary
            // source directory readable so that UID can compile the submitted file.
            dir.toFile().setReadable(true, false);
            dir.toFile().setExecutable(true, false);
            source.toFile().setReadable(true, false);

            Process process = new ProcessBuilder(
                    "docker", "run", "--rm", "-i", "--name", name,
                    "--network", "none", "--memory", "256m", "--memory-swap", "256m",
                    "--cpus", "1", "--pids-limit", "64",
                    "--read-only", "--tmpfs", "/tmp:size=32m",
                    "--cap-drop", "ALL", "--security-opt", "no-new-privileges",
                    "--user", "65534:65534", "--log-driver", "none",
                    "-v", dir.toAbsolutePath() + ":/code:ro",
                    "eclipse-temurin:25-jdk",
                    "timeout", "10", "sh", "-c",
                    "javac -d /tmp /code/Main.java && java -cp /tmp Main")
                    .redirectErrorStream(true)
                    .start();

            var output = new ByteArrayOutputStream();
            Thread reader = Thread.ofVirtual().start(() -> {
                try (InputStream stream = process.getInputStream()) {
                    byte[] buffer = new byte[1024];
                    int count;
                    while ((count = stream.read(buffer)) != -1) {
                        int remaining = MAX_OUTPUT - output.size();
                        if (remaining > 0) {
                            output.write(buffer, 0, Math.min(count, remaining));
                        }
                    }
                } catch (IOException ignored) {
                    // The process may close its stream during timeout cleanup.
                }
            });

            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write((input == null ? "" : input).getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // The program may finish without consuming standard input.
            }

            if (!process.waitFor(20, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return new RunResult("Time limit exceeded", 124);
            }

            reader.join(1000);
            int exitCode = process.exitValue();
            String result = exitCode == 124
                    ? "Time limit exceeded"
                    : output.toString(StandardCharsets.UTF_8);
            return new RunResult(result, exitCode);
        } finally {
            try {
                Process cleanup = new ProcessBuilder("docker", "rm", "-f", name)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .redirectError(ProcessBuilder.Redirect.DISCARD)
                        .start();
                cleanup.waitFor(3, TimeUnit.SECONDS);
                if (cleanup.isAlive()) cleanup.destroyForcibly();
            } catch (IOException ignored) {
                // The container may already have been removed by Docker.
            } finally {
                if (dir != null) {
                    Files.deleteIfExists(dir.resolve("Main.java"));
                    Files.deleteIfExists(dir);
                }
                slots.release();
            }
        }
    }
}
