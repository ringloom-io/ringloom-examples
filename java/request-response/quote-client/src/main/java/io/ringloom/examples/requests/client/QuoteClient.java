// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests.client;

import io.ringloom.examples.requests.Quote;
import io.ringloom.examples.requests.QuoteRequest;
import io.ringloom.examples.requests.QuoteTemplates;
import io.ringloom.framework.annotation.RequestMode;
import io.ringloom.framework.annotation.RingloomClient;
import io.ringloom.framework.annotation.RingloomRequest;
import io.ringloom.framework.request.RequestTimeout;
import io.ringloom.framework.request.RingloomRequestException;

// tag::client[]
/**
 * A blocking request: the generated method sends a {@code QuoteRequest}, parks the calling virtual
 * thread, and returns when the {@code Quote} with the same correlation id arrives.
 */
@RingloomClient(service = "quote-service")
public interface QuoteClient {
    @RingloomRequest(
            templateId = QuoteTemplates.QUOTE_REQUEST,
            responseTemplateId = QuoteTemplates.QUOTE,
            serializer = "fory",
            mode = RequestMode.VIRTUAL_THREAD_BLOCKING)
    Quote requestQuote(QuoteRequest request, RequestTimeout timeout)
            throws RingloomRequestException, InterruptedException;
}
// end::client[]
