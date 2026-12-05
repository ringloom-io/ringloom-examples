// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * Runs samples the way the guides do: the broker and each installed application as separate
 * processes, in a fresh workspace, with copies of the samples' own configuration files.
 */
abstract class SampleTest {
    static final Path ROOT = Path.of(System.getProperty("examples.root"));
    private static final String SAMPLE_PREFIX = "/tmp/ringloom-examples";

    @TempDir
    Path workspace;

    private final List<Process> processes = new ArrayList<>();

    Process startBroker() throws Exception {
        Process broker = start("broker", System.getProperty("ringloom.broker"), "--config",
                copyConfig("config/broker.properties"));
        await(() -> Files.exists(workspace.resolve("storage/examples/services/broker_1.dat")), "broker metadata");
        return broker;
    }

    @AfterEach
    void stopAll() throws InterruptedException {
        for (Process process : processes.reversed()) {
            process.destroy();
            if (!process.waitFor(10, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        }
    }

    /** The sample's own file with /tmp/ringloom-examples moved into this test's workspace. */
    String copyConfig(String relative) throws IOException {
        String text = Files.readString(ROOT.resolve(relative)).replace(SAMPLE_PREFIX, workspace.toString());
        Path copy = workspace.resolve(Path.of(relative).getFileName());
        Files.writeString(copy, text);
        return copy.toString();
    }

    /** The start script that {@code installDist} wrote for a sample project such as "topics/publisher". */
    static String installed(String project) {
        String name = Path.of(project).getFileName().toString();
        return ROOT.resolve(project).resolve("build/install").resolve(name).resolve("bin").resolve(name).toString();
    }

    Process start(String name, String... command) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .redirectOutput(workspace.resolve(name + ".log").toFile());
        // The start scripts use JAVA_HOME; run them on this JDK 25 toolchain.
        builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
        Process process = builder.start();
        processes.add(process);
        return process;
    }

    /** Sends SIGTERM, as Ctrl+C would, and waits for the process to exit. */
    void stop(Process process, String description) throws InterruptedException {
        processes.remove(process);
        process.destroy();
        if (!process.waitFor(20, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new AssertionError(description + " did not stop");
        }
    }

    String log(String name) {
        try {
            return Files.readString(workspace.resolve(name + ".log"));
        } catch (IOException e) {
            return "";
        }
    }

    /** Lines of a process log that start with {@code prefix}, in order. */
    List<String> lines(String name, String prefix) {
        return log(name).lines().filter(line -> line.startsWith(prefix)).toList();
    }

    void await(BooleanSupplier condition, String description) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(20).toNanos();
        while (!condition.getAsBoolean()) {
            for (Process process : processes) {
                if (!process.isAlive() && process.exitValue() != 0) {
                    throw new AssertionError(description + ": a process exited with " + process.exitValue());
                }
            }
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Timed out waiting for " + description);
            }
            Thread.sleep(20);
        }
    }
}
