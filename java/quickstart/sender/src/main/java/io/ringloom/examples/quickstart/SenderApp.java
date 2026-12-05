// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.quickstart;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.RingloomRuntime;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.service.RingloomStatus;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;

/** Sends ten greetings to the "greeter" service, then exits. */
@RingloomApplication(service = "greeting-sender")
public final class SenderApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/sender.yaml");
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 10;
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start();
                Arena arena = Arena.ofConfined()) {
            // tag::send[]
            RingloomRuntime runtime = app.runtime();
            awaitService(runtime, "greeter", Duration.ofSeconds(10));
            GreeterClient greeter = runtime.generatedClient(GreeterClient.class);

            int sent = 0;
            int failed = 0;
            for (int i = 1; i <= count; i++) {
                MemorySegment payload = arena.allocateFrom("hello #" + i, StandardCharsets.UTF_8);
                // allocateFrom adds a terminating zero byte; send only the text.
                int status = greeter.greet(payload.asSlice(0, payload.byteSize() - 1));
                if (status == RingloomStatus.OK) {
                    sent++;
                } else {
                    failed++;
                }
            }
            System.out.printf("sender: sent=%d failed=%d%n", sent, failed);
            // end::send[]
            if (failed > 0) {
                System.exit(1);
            }
        }
    }

    // tag::discovery[]
    /** The broker announces service instances asynchronously; wait for the first one. */
    static void awaitService(RingloomRuntime runtime, String service, Duration timeout) throws InterruptedException {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (runtime.lowLevelClient(service).targetServices().isEmpty()) {
            if (System.nanoTime() > deadline) {
                throw new IllegalStateException("No instance of '" + service + "' registered within " + timeout);
            }
            Thread.sleep(10);
        }
    }
    // end::discovery[]
}
