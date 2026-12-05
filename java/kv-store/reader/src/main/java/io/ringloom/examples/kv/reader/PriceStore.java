// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv.reader;

import io.ringloom.examples.kv.Price;
import io.ringloom.framework.annotation.RingloomKvGet;
import io.ringloom.framework.annotation.RingloomKvStore;
import io.ringloom.framework.kv.KvReaderOperations;

// tag::store[]
/** Read side of the "prices" store. Reads go to this host's local replica, not to the broker. */
@RingloomKvStore(name = "prices", serializer = "fory")
public interface PriceStore extends KvReaderOperations {
    /** Returns null while the key is missing or before the store has received any data. */
    @RingloomKvGet
    Price get(String symbol);
}
// end::store[]
