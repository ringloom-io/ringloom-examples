// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.quickstart;

import io.ringloom.framework.annotation.RingloomHandler;
import io.ringloom.framework.annotation.RingloomServiceComponent;
import io.ringloom.framework.dispatch.MessageContext;
import io.ringloom.service.RingloomStatus;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;

// tag::handler[]
@RingloomServiceComponent
public final class GreetingHandlers {
    private long received;

    /** Template id 1 must match {@code GreeterClient.greet}. Runs on the consumer thread. */
    @RingloomHandler(templateId = 1)
    public int onGreeting(MemorySegment payload, MessageContext context) {
        // The segment points into the receive ring and is only valid during this call.
        String text = new String(payload.toArray(ValueLayout.JAVA_BYTE), StandardCharsets.UTF_8);
        received++;
        System.out.printf("greeter received #%d: %s%n", received, text);
        return RingloomStatus.OK;
    }
}
// end::handler[]
