// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv.reader;

import io.ringloom.examples.kv.Price;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Reads AAPL from the local replica ten times a second and reports each new writer epoch. */
@RingloomApplication(service = "price-reader")
public final class PriceReaderApp {
    private long lastEpoch;
    private long reads;

    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/price-reader.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            PriceStore prices = app.runtime().generatedClient(PriceStore.class);
            PriceReaderApp reader = new PriceReaderApp();
            System.out.println("price-reader ready");
            app.runtime().scheduler().scheduleAtFixedRate(0, 100, TimeUnit.MILLISECONDS, rt -> reader.read(prices));
            app.awaitShutdown();
        }
    }

    // tag::read[]
    private void read(PriceStore prices) {
        Price price = prices.get("AAPL"); // a local shared-memory read: no broker round trip
        if (price == null) {
            return; // no writer has published yet
        }
        reads++;
        if (price.writerEpoch() != lastEpoch) {
            lastEpoch = price.writerEpoch();
            System.out.printf("price-reader: AAPL bid=%d ask=%d update=%d writer epoch %d (reads=%d)%n",
                    price.bidCents(), price.askCents(), price.updateId(), price.writerEpoch(), reads);
        }
    }
    // end::read[]
}
