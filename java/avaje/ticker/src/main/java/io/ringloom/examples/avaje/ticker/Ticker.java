// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.ticker;

import io.avaje.inject.Component;
import io.avaje.inject.External;
import io.ringloom.framework.annotation.RingloomSchedule;
import io.ringloom.service.RingloomStatus;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

// tag::ticker[]
@Component
public final class Ticker {
    private final MonitorClient monitor;
    private final MemorySegment payload = Arena.ofAuto().allocate(ValueLayout.JAVA_LONG);
    private long tick;
    private long unsent;

    /** Avaje injects the generated client. @External: the RingLoom module supplies it at runtime. */
    Ticker(@External MonitorClient monitor) {
        this.monitor = monitor;
    }

    /** The processor registers this with the runtime scheduler; it runs on the control thread. */
    @RingloomSchedule(initialDelayMillis = 500, fixedRateMillis = 100)
    public void sendTick() {
        payload.set(ValueLayout.JAVA_LONG, 0, tick + 1);
        if (monitor.tick(payload) == RingloomStatus.OK) {
            tick++;
            if (tick % 10 == 0) {
                System.out.printf("ticker: sent=%d unsent=%d%n", tick, unsent);
            }
        } else {
            unsent++; // e.g. NO_AVAILABLE_INSTANCE until the monitor has registered
        }
    }
}
// end::ticker[]
