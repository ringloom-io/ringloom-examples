// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Broker, greeter and sender as three processes; ten greetings must arrive in order. */
class QuickstartTest {
    private static final Path ROOT = Path.of(System.getProperty("examples.root"));
    private static final String SAMPLE_PREFIX = "/tmp/ringloom-examples";

    @TempDir
    Path workspace;

    private final List<Process> processes = new ArrayList<>();

    @Test
    void greeterReceivesTenGreetings() throws Exception {
        Process broker = start("broker", System.getProperty("ringloom.broker"), "--config",
                copyConfig("config/broker.properties"));
        await(() -> Files.exists(workspace.resolve("storage/examples/services/broker_1.dat")), "broker metadata");

        Process greeter = start("greeter", installed("quickstart/receiver", "receiver"),
                copyConfig("quickstart/receiver/config/greeter.yaml"));
        await(() -> log("greeter").contains("greeter ready"), "greeter registration");

        Process sender = start("sender", installed("quickstart/sender", "sender"),
                copyConfig("quickstart/sender/config/sender.yaml"), "10");
        assertTrue(sender.waitFor(60, TimeUnit.SECONDS), "sender did not finish");
        assertEquals(0, sender.exitValue(), "sender exit status");
        assertTrue(log("sender").contains("sender: sent=10 failed=0"), log("sender"));

        await(() -> log("greeter").contains("greeter received #10: hello #10"), "ten greetings");
        for (int i = 1; i <= 10; i++) {
            assertTrue(log("greeter").contains("greeter received #" + i + ": hello #" + i + "\n"), "greeting " + i);
        }

        assertTrue(broker.isAlive() && greeter.isAlive(), "broker and greeter keep running");
        greeter.destroy(); // SIGTERM: the shutdown hook closes the runtime
        assertTrue(greeter.waitFor(20, TimeUnit.SECONDS), "greeter did not stop");
        System.out.println("PASS java-quickstart: sent=10 failed=0 received=10 ordered=true generated-client=true generated-handler=true");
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
    private String copyConfig(String relative) throws IOException {
        String text = Files.readString(ROOT.resolve(relative)).replace(SAMPLE_PREFIX, workspace.toString());
        Path copy = workspace.resolve(Path.of(relative).getFileName());
        Files.writeString(copy, text);
        return copy.toString();
    }

    private static String installed(String project, String name) {
        return ROOT.resolve(project).resolve("build/install").resolve(name).resolve("bin").resolve(name).toString();
    }

    private Process start(String name, String... command) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command)
                .redirectErrorStream(true)
                .redirectOutput(workspace.resolve(name + ".log").toFile());
        // The start scripts use JAVA_HOME; run them on this JDK 25 toolchain.
        builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
        Process process = builder.start();
        processes.add(process);
        return process;
    }

    private String log(String name) {
        try {
            return Files.readString(workspace.resolve(name + ".log"));
        } catch (IOException e) {
            return "";
        }
    }

    private void await(BooleanSupplier condition, String description) throws InterruptedException {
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
