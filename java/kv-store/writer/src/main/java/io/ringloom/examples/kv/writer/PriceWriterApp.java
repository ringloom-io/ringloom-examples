// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv.writer;

import io.ringloom.examples.kv.Price;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.RingloomRuntime;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.kv.KvWriterState;
import io.ringloom.service.RingloomStatus;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Holds the "prices" writer lease and rewrites every symbol's price four times a second. Start a
 * second instance and it waits as a standby; stop the first and the standby takes over.
 */
@RingloomApplication(service = "price-writer")
public final class PriceWriterApp {
    private static final List<String> SYMBOLS = List.of("AAPL", "MSFT", "NVDA");
    private static final long[] MID_CENTS = {18_942, 42_713, 92_461};

    private final PriceStoreWriter prices;
    private long updateId;

    private PriceWriterApp(PriceStoreWriter prices) {
        this.prices = prices;
    }

    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/price-writer.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            RingloomRuntime runtime = app.runtime();
            PriceWriterApp writer = new PriceWriterApp(runtime.generatedClient(PriceStoreWriter.class));
            System.out.printf("price-writer ready (lease %s)%n", writer.prices.writerState());
            runtime.scheduler().scheduleAtFixedRate(0, 250, TimeUnit.MILLISECONDS, rt -> writer.publish());
            app.awaitShutdown(); // Ctrl+C releases the lease; a standby writer then takes over
        }
    }

    // tag::publish[]
    /** Runs on the scheduler; does nothing while this instance is a standby. */
    private void publish() {
        if (prices.writerState() != KvWriterState.GRANTED || prices.beginBatch() != RingloomStatus.OK) {
            return;
        }
        long epoch = prices.writerEpoch();
        updateId++;
        for (int i = 0; i < SYMBOLS.size(); i++) {
            long mid = MID_CENTS[i] + updateId % 5;
            prices.put(SYMBOLS.get(i), new Price(SYMBOLS.get(i), mid - 1, mid + 1, updateId, epoch));
        }
        // The batch is one replicated write: readers see all three prices change together.
        if (prices.commitBatch() != RingloomStatus.OK) {
            prices.abandonBatch();
        }
    }
    // end::publish[]
}
