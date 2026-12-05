// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.quickstart;

import io.ringloom.framework.annotation.RingloomClient;
import io.ringloom.framework.annotation.RingloomRequest;
import java.lang.foreign.MemorySegment;

// tag::client[]
/** The annotation processor generates the implementation of this interface. */
@RingloomClient(service = "greeter")
public interface GreeterClient {
    /** Returns a {@code RingloomStatus} code; {@code OK} means the message is in the greeter's ring. */
    @RingloomRequest(templateId = 1)
    int greet(MemorySegment payload);
}
// end::client[]
