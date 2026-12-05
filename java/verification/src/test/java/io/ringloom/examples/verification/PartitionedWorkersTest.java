// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * 200 SBE deposits for 8 interleaved accounts into a ledger on four partitioned workers. Every
 * account must be handled by one worker, in send order, and more than one worker must be used.
 */
class PartitionedWorkersTest extends SampleTest {
    @Test
    void eachAccountStaysOrderedOnOneWorker() throws Exception {
        Process broker = startBroker();
        Process ledger = start("ledger", installed("partitioned-workers/ledger"),
                copyConfig("partitioned-workers/ledger/config/ledger.yaml"));
        await(() -> log("ledger").contains("ledger ready"), "ledger registration");

        Process sender = start("deposit-sender", installed("partitioned-workers/sender"),
                copyConfig("partitioned-workers/sender/config/deposit-sender.yaml"));
        assertTrue(sender.waitFor(60, TimeUnit.SECONDS), "sender did not finish");
        assertEquals(0, sender.exitValue(), "sender exit status\n" + log("deposit-sender"));
        assertTrue(log("deposit-sender").contains("deposit-sender: accounts=8 sent=200 failed=0"), log("deposit-sender"));

        await(() -> lines("ledger", "ledger: account ").size() == 8, "eight account totals");
        Set<String> workers = new TreeSet<>();
        for (long account = 1; account <= 8; account++) {
            String prefix = "ledger: account " + account + " deposits=25 balance=" + (2_500 * account)
                    + " in-order=true one-worker=true on ringloom-worker-";
            List<String> totals = lines("ledger", prefix);
            assertEquals(1, totals.size(), "account " + account + "\n" + log("ledger"));
            workers.add(totals.getFirst().substring(prefix.length() - "ringloom-worker-".length()));
        }
        assertTrue(workers.size() > 1, "accounts spread over several workers: " + workers);

        assertTrue(broker.isAlive() && ledger.isAlive(), "broker and ledger keep running");
        System.out.println("PASS java-partitioned-workers: sent=200 failed=0 accounts=8 in-order=8 one-worker=8 workers-used="
                + workers.size());
    }
}
