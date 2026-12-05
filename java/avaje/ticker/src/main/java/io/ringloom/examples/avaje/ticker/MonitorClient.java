// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.ticker;

import io.ringloom.framework.annotation.RingloomClient;
import io.ringloom.framework.annotation.RingloomRequest;
import java.lang.foreign.MemorySegment;

/** Generated client; the Avaje module registers the implementation as a bean. */
@RingloomClient(service = "monitor")
public interface MonitorClient {
    /** The payload is the tick number as an 8-byte little-endian long. */
    @RingloomRequest(templateId = 40)
    int tick(MemorySegment payload);
}
