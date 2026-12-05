// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.monitor;

import io.avaje.inject.Component;
import io.ringloom.framework.annotation.RingloomHandler;
import io.ringloom.framework.annotation.RingloomSchedule;
import io.ringloom.framework.dispatch.MessageContext;
import io.ringloom.service.RingloomStatus;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

// tag::handlers[]
/** An Avaje component with a RingLoom handler and a RingLoom schedule. */
@Component
public final class TickHandlers {
    private final TickStats stats;

    TickHandlers(TickStats stats) { // constructor injection of an application bean
        this.stats = stats;
    }

    @RingloomHandler(templateId = 40)
    public int onTick(MemorySegment payload, MessageContext context) {
        stats.record(payload.get(ValueLayout.JAVA_LONG, 0), context.runtime().metrics());
        return RingloomStatus.OK;
    }

    @RingloomSchedule(initialDelayMillis = 1000, fixedRateMillis = 1000)
    public void report() {
        System.out.printf("monitor: last-tick=%d in-order=%b%n", stats.lastTick(), stats.inOrder());
    }
}
// end::handlers[]
