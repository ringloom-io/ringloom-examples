// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests.service;

import io.ringloom.examples.requests.Quote;
import io.ringloom.examples.requests.QuoteTemplates;
import io.ringloom.framework.annotation.RingloomClient;
import io.ringloom.framework.annotation.RingloomRequest;
import io.ringloom.framework.annotation.RoutingMode;
import io.ringloom.framework.dispatch.MessageContext;

// tag::reply-client[]
/**
 * Sends replies. DIRECT routing uses the request's {@code MessageContext} to address the exact
 * instance that asked and to echo its correlation id.
 */
@RingloomClient(service = "quote-client")
public interface QuoteReplies {
    @RingloomRequest(templateId = QuoteTemplates.QUOTE, serializer = "fory", routing = RoutingMode.DIRECT)
    int reply(Quote quote, MessageContext replyTo);
}
// end::reply-client[]
