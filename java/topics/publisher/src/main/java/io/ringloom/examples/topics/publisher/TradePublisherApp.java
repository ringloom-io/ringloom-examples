// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics.publisher;

import io.ringloom.examples.topics.Trade;
import io.ringloom.examples.topics.TradeSerializers;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.topic.ack.AckCallback;
import io.ringloom.framework.topic.ack.AckStatus;
import io.ringloom.service.RingloomStatus;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Appends trades to the "trades" topic, waits for every acknowledgement, then exits. */
@RingloomApplication(service = "trade-publisher")
public final class TradePublisherApp {
    private static final List<String> SYMBOLS = List.of("AAPL", "MSFT", "NVDA");

    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/trade-publisher.yaml");
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 10;
        long firstId = args.length > 2 ? Long.parseLong(args[2]) : 1;
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config)
                .serializerRegistry(TradeSerializers.registry())
                .start()) {
            // tag::publish[]
            TradesPublisher trades = app.runtime().generatedClient(TradesPublisher.class);
            CountDownLatch pending = new CountDownLatch(count);
            AtomicInteger acked = new AtomicInteger();
            // Runs on the framework control thread once per accepted publish.
            AckCallback onAck = (publishIndex, status, userContext) -> {
                if (status == AckStatus.ACKED) {
                    acked.incrementAndGet();
                } else {
                    System.out.printf("trade %s not acknowledged: %s%n", userContext, status);
                }
                pending.countDown();
            };

            int rejected = 0;
            for (int i = 0; i < count; i++) {
                long tradeId = firstId + i;
                Trade trade = new Trade(tradeId, SYMBOLS.get(i % SYMBOLS.size()), 100 + i, 18_900 + i);
                if (trades.publish(trade, onAck, tradeId) != RingloomStatus.OK) {
                    rejected++;
                    pending.countDown(); // no callback follows a rejected publish
                }
            }
            boolean complete = pending.await(10, TimeUnit.SECONDS);
            System.out.printf("trade-publisher: published=%d rejected=%d acked=%d%n", count - rejected, rejected, acked.get());
            // end::publish[]
            if (!complete || acked.get() != count) {
                System.exit(1);
            }
        }
    }
}
