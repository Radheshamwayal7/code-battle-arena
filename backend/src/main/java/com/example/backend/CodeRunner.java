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
            Files.writeString(dir.resolve("Main.java"), code);

            Process process = new ProcessBuilder(
                    "docker", "run", "--rm", "-i", "--name", name,
                    "--network", "none", "--memory", "256m", "--memory-swap", "256m",
                    "--cpus", "1", "--pids-limit", "64",
                    "--read-only", "--tmpfs", "/tmp:size=32m",
                    "--cap-drop", "ALL", "--security-opt", "no-new-privileges",
                    "--user", "65534:65534", "--log-driver", "none",
                    "-v", dir.toAbsolutePath() + ":/code:ro",
                    "eclipse-temurin:25-jdk",
                    "timeout", "10", "sh", "-c", "javac -d /tmp /code/Main.java && java -cp /tmp Main")
                    .redirectErrorStream(true)
                    .start();

            var output = new ByteArrayOutputStream();
            Thread reader = Thread.ofVirtual().start(() -> {
                try (InputStream in = process.getInputStream()) {
                    byte[] buffer = new byte[1024];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        int room = MAX_OUTPUT - output.size();
                        if (room > 0) output.write(buffer, 0, Math.min(n, room));
                    }
                } catch (IOException ignored) {
                }
            });

            try (OutputStream stdin = process.getOutputStream()) {
                stdin.write(input.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ignored) {
                // the program ended before reading its input
            }

            if (!process.waitFor(20, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return new RunResult("Time limit exceeded", 124);
            }
            reader.join(1000);
            int exit = process.exitValue();
            String text = exit == 124 ? "Time limit exceeded" : output.toString(StandardCharsets.UTF_8);
            return new RunResult(text, exit);
        } finally {
            new ProcessBuilder("docker", "rm", "-f", name)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start().waitFor();
            if (dir != null) {
                Files.deleteIfExists(dir.resolve("Main.java"));
                Files.deleteIfExists(dir);
            }
            slots.release();
        }
    }
}