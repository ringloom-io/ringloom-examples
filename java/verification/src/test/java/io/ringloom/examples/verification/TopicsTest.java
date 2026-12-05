// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Ten acknowledged appends before any subscriber exists, then a subscriber that replays them from
 * the start, then five more appends delivered live.
 */
class TopicsTest extends SampleTest {
    @Test
    void lateSubscriberReplaysThenFollows() throws Exception {
        Process broker = startBroker();
        String publisherConfig = copyConfig("topics/publisher/config/trade-publisher.yaml");

        publish("publisher-1", publisherConfig, 10, 1);

        Process subscriber = start("trade-subscriber", installed("topics/subscriber"),
                copyConfig("topics/subscriber/config/trade-subscriber.yaml"));
        await(() -> log("trade-subscriber").contains("trade-subscriber #10: trade 10 "), "replay of ten trades");

        publish("publisher-2", publisherConfig, 5, 11);
        await(() -> log("trade-subscriber").contains("trade-subscriber #15: trade 15 "), "five live trades");

        List<String> received = lines("trade-subscriber", "trade-subscriber #");
        assertEquals(15, received.size(), "exactly fifteen deliveries\n" + log("trade-subscriber"));
        for (int i = 1; i <= 15; i++) {
            assertTrue(received.get(i - 1).startsWith("trade-subscriber #" + i + ": trade " + i + " "),
                    "delivery " + i + " in publish order: " + received.get(i - 1));
        }

        assertTrue(broker.isAlive() && subscriber.isAlive(), "broker and subscriber keep running");
        System.out.println("PASS java-topics: published=15 acked=15 replayed=10 live=5 ordered=true");
    }

    private void publish(String name, String config, int count, int firstId) throws Exception {
        Process publisher = start(name, installed("topics/publisher"), config, String.valueOf(count), String.valueOf(firstId));
        assertTrue(publisher.waitFor(60, TimeUnit.SECONDS), name + " did not finish");
        assertEquals(0, publisher.exitValue(), name + " exit status\n" + log(name));
        assertTrue(log(name).contains("trade-publisher: published=" + count + " rejected=0 acked=" + count), log(name));
    }
}
