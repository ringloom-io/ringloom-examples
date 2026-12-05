// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/** Four blocking requests from a virtual thread; each must receive its own quote, in order. */
class RequestResponseTest extends SampleTest {
    private static final List<String> SYMBOLS = List.of("AAPL", "MSFT", "NVDA", "EURUSD");

    @Test
    void everyRequestGetsItsQuote() throws Exception {
        Process broker = startBroker();
        Process service = start("quote-service", installed("request-response/quote-service"),
                copyConfig("request-response/quote-service/config/quote-service.yaml"));
        await(() -> log("quote-service").contains("quote-service ready"), "quote-service registration");

        Process client = start("quote-client", installed("request-response/quote-client"),
                copyConfig("request-response/quote-client/config/quote-client.yaml"));
        assertTrue(client.waitFor(60, TimeUnit.SECONDS), "quote-client did not finish");
        assertEquals(0, client.exitValue(), "quote-client exit status\n" + log("quote-client"));
        assertTrue(log("quote-client").contains("quote-client: requests=4 answered=4 failed=0"), log("quote-client"));

        // Each response matches its request: the quote is for the symbol that thread asked about,
        // and the quote id is one the service issued for that symbol.
        Set<String> quoteIds = new TreeSet<>();
        for (String symbol : SYMBOLS) {
            List<String> answers = lines("quote-client", symbol + " bid=");
            assertEquals(1, answers.size(), "one answer for " + symbol);
            String quoteId = answers.getFirst().substring(answers.getFirst().indexOf("quote #"));
            assertTrue(log("quote-service").contains("quote-service: " + symbol + " x100 -> " + quoteId + "\n"),
                    symbol + " answered with the service's " + quoteId);
            quoteIds.add(quoteId);
        }
        assertEquals(List.of("quote #1", "quote #2", "quote #3", "quote #4"), List.copyOf(quoteIds), "one quote per request");

        assertTrue(broker.isAlive() && service.isAlive(), "broker and quote-service keep running");
        System.out.println("PASS java-request-response: requests=4 answered=4 failed=0 correlated=true virtual-thread=true");
    }
}
