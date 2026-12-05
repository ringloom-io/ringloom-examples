// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests.client;

import io.ringloom.examples.requests.Quote;
import io.ringloom.examples.requests.QuoteRequest;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.RingloomRuntime;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.request.RequestTimeout;
import io.ringloom.framework.request.RingloomRequestException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Requests one quote per symbol from a virtual thread, then exits. */
@RingloomApplication(service = "quote-client")
public final class QuoteClientApp {
    private static final List<String> SYMBOLS = List.of("AAPL", "MSFT", "NVDA", "EURUSD");

    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/quote-client.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            // tag::requests[]
            RingloomRuntime runtime = app.runtime();
            awaitService(runtime, "quote-service", Duration.ofSeconds(10));
            QuoteClient quotes = runtime.generatedClient(QuoteClient.class);

            // Blocking requests park a virtual thread, not a platform thread, while they wait.
            // Framework 0.1.0's serializer lookup is not safe for concurrent sends, so one
            // virtual thread sends the requests in turn.
            AtomicInteger answered = new AtomicInteger();
            AtomicInteger failed = new AtomicInteger();
            Thread requests = Thread.ofVirtual().start(() -> {
                for (String symbol : SYMBOLS) {
                    try {
                        Quote quote = quotes.requestQuote(new QuoteRequest(symbol, 100), RequestTimeout.ofMillis(2_000));
                        System.out.printf("%s bid=%d ask=%d quote #%d%n",
                                quote.symbol(), quote.bidCents(), quote.askCents(), quote.quoteId());
                        answered.incrementAndGet();
                    } catch (RingloomRequestException e) {
                        // Timeouts and send failures arrive here with a RingloomStatus code.
                        System.out.printf("%s failed: status=%d%n", symbol, e.status());
                        failed.incrementAndGet();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            });
            requests.join();
            System.out.printf("quote-client: requests=%d answered=%d failed=%d%n",
                    SYMBOLS.size(), answered.get(), failed.get());
            // end::requests[]
            if (answered.get() != SYMBOLS.size()) {
                System.exit(1);
            }
        }
    }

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
}
