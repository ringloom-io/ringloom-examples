// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.monitor;

import io.avaje.inject.External;
import io.ringloom.framework.metrics.RingloomCounter;
import io.ringloom.framework.metrics.RingloomMetrics;
import jakarta.inject.Singleton;

// tag::stats[]
/** An ordinary application bean. It records ticks in a native-backed RingLoom counter. */
@Singleton
public final class TickStats {
    static final String TICKS = "monitor.ticks";

    private final RingloomMetrics metrics;
    private RingloomCounter ticks;
    private volatile long lastTick;
    private volatile boolean inOrder = true;

    TickStats(@External RingloomMetrics metrics) {
        this.metrics = metrics;
    }

    void record(long tick) {
        if (ticks == null) {
            ticks = metrics.registerCounter(TICKS); // the native registry exists once the runtime runs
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
