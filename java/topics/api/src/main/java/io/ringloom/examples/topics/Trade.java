// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics;

// tag::message[]
/** One trade appended to the "trades" topic. The price is in cents. */
public record Trade(long tradeId, String symbol, long quantity, long priceCents) {}
// end::message[]
