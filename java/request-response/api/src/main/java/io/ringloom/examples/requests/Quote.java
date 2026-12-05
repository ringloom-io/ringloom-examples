// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests;

// tag::messages[]
/** The quote service's answer. Prices are in cents. */
public record Quote(String symbol, long bidCents, long askCents, long quoteId) {}
// end::messages[]
