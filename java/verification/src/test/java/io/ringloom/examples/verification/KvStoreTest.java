// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A reader, an active writer and a standby writer. Stopping the active writer hands the lease to
 * the standby, and the reader's local replica shows values from the new writer epoch.
 */
class KvStoreTest extends SampleTest {
    @Test
    void standbyWriterTakesOver() throws Exception {
        Process broker = startBroker();
        String writerConfig = copyConfig("kv-store/writer/config/price-writer.yaml");

        Process reader = start("price-reader", installed("kv-store/reader"),
                copyConfig("kv-store/reader/config/price-reader.yaml"));
        await(() -> log("price-reader").contains("price-reader ready"), "reader startup");

        Process first = start("writer-1", installed("kv-store/writer"), writerConfig);
        await(() -> log("writer-1").contains("price-writer: lease null -> GRANTED (epoch 1)"), "first writer lease");
        await(() -> log("price-reader").contains("writer epoch 1 "), "reader sees epoch 1");

        Process second = start("writer-2", installed("kv-store/writer"), writerConfig);
        await(() -> log("writer-2").contains("price-writer: lease null -> QUEUED (epoch 0)"), "second writer queued");

        stop(first, "first writer"); // the shutdown hook closes the runtime and releases the lease
        await(() -> log("writer-2").contains("price-writer: lease QUEUED -> GRANTED (epoch 2)"), "standby takeover");
        await(() -> log("price-reader").contains("writer epoch 2 "), "reader sees epoch 2");

        assertTrue(broker.isAlive() && reader.isAlive() && second.isAlive(), "broker, reader and new writer keep running");
        System.out.println("PASS java-kv-store: lease=GRANTED standby=QUEUED takeover-epoch=2 reader-epochs=1,2");
    }
}
