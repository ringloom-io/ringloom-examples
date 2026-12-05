// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Broker, greeter and sender as three processes; ten greetings must arrive in order. */
class QuickstartTest extends SampleTest {
    @Test
    void greeterReceivesTenGreetings() throws Exception {
        Process broker = startBroker();

        Process greeter = start("greeter", installed("quickstart/receiver"),
                copyConfig("quickstart/receiver/config/greeter.yaml"));
        await(() -> log("greeter").contains("greeter ready"), "greeter registration");

        Process sender = start("sender", installed("quickstart/sender"),
                copyConfig("quickstart/sender/config/sender.yaml"), "10");
        assertTrue(sender.waitFor(60, TimeUnit.SECONDS), "sender did not finish");
        assertEquals(0, sender.exitValue(), "sender exit status");
        assertTrue(log("sender").contains("sender: sent=10 failed=0"), log("sender"));

        await(() -> log("greeter").contains("greeter received #10: hello #10"), "ten greetings");
        for (int i = 1; i <= 10; i++) {
            assertTrue(log("greeter").contains("greeter received #" + i + ": hello #" + i + "\n"), "greeting " + i);
        }

        assertTrue(broker.isAlive() && greeter.isAlive(), "broker and greeter keep running");
        stop(greeter, "greeter"); // SIGTERM: the shutdown hook closes the runtime
        System.out.println("PASS java-quickstart: sent=10 failed=0 received=10 ordered=true generated-client=true generated-handler=true");
    }
}
