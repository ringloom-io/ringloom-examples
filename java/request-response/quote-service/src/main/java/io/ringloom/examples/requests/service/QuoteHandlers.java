// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests.service;

import io.ringloom.examples.requests.Quote;
import io.ringloom.examples.requests.QuoteRequest;
import io.ringloom.examples.requests.QuoteTemplates;
import io.ringloom.framework.annotation.RingloomHandler;
import io.ringloom.framework.annotation.RingloomServiceComponent;
import io.ringloom.framework.dispatch.MessageContext;

// tag::handler[]
@RingloomServiceComponent
public final class QuoteHandlers {
    private QuoteReplies replies;
    private long nextQuoteId = 1;

    /** The Fory serializer decodes the payload into a {@code QuoteRequest} record. */
    @RingloomHandler(templateId = QuoteTemplates.QUOTE_REQUEST, serializer = "fory")
    public int onQuoteRequest(QuoteRequest request, MessageContext context) {
        if (replies == null) {
            replies = context.runtime().generatedClient(QuoteReplies.class);
        }
        long mid = midCents(request.symbol());
        long spread = Math.max(1, request.quantity() / 100);
        Quote quote = new Quote(request.symbol(), mid - spread, mid + spread, nextQuoteId++);
        System.out.printf("quote-service: %s x%d -> quote #%d%n", request.symbol(), request.quantity(), quote.quoteId());
        return replies.reply(quote, context);
    }

    private static long midCents(String symbol) {
        return switch (symbol) {
            case "AAPL" -> 18_942;
            case "MSFT" -> 42_713;
            case "NVDA" -> 92_461;
            default -> 10_000;
        };
    }
}
// end::handler[]
