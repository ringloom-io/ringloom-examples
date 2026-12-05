// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.monitor;

import io.ringloom.framework.metrics.RingloomCounter;
import io.ringloom.framework.metrics.RingloomMetrics;
import jakarta.inject.Singleton;

// tag::stats[]
/** An ordinary application bean. It records ticks in a native-backed RingLoom counter. */
@Singleton
public final class TickStats {
    static final String TICKS = "monitor.ticks";

    private RingloomCounter ticks;
    private volatile long lastTick;
    private volatile boolean inOrder = true;

    void record(long tick, RingloomMetrics metrics) {
        if (ticks == null) {
            ticks = metrics.registerCounter(TICKS);
        }
        inOrder &= tick == lastTick + 1;
        lastTick = tick;
        ticks.increment();
    }

    long lastTick() {
        return lastTick;
    }

    boolean inOrder() {
        return inOrder;
    }
}
// end::stats[]
