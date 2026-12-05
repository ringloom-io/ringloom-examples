// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv.writer;

import io.ringloom.examples.kv.Price;
import io.ringloom.framework.annotation.RingloomKvPut;
import io.ringloom.framework.annotation.RingloomKvStore;
import io.ringloom.framework.kv.KvWriterOperations;

// tag::store[]
/**
 * Write side of the replicated "prices" store. Only the service holding the writer lease can
 * write; KvWriterOperations adds the lease state, epoch and batch methods.
 */
@RingloomKvStore(name = "prices", serializer = "fory")
public interface PriceStoreWriter extends KvWriterOperations {
    @RingloomKvPut
    int put(String symbol, Price price);
}
// end::store[]
