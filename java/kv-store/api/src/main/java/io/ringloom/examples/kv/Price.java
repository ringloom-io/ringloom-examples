// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv;

// tag::value[]
/**
 * The value stored per symbol. Prices are in cents. {@code writerEpoch} records which writer lease
 * produced the value, so readers can see a takeover.
 */
public record Price(String symbol, long bidCents, long askCents, long updateId, long writerEpoch) {}
// end::value[]
