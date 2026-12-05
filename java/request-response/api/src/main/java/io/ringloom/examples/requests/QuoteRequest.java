// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests;

// tag::messages[]
/** Asks the quote service to price {@code quantity} units of {@code symbol}. */
public record QuoteRequest(String symbol, long quantity) {}
// end::messages[]
