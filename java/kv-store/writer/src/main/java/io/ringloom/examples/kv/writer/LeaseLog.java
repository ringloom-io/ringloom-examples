// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.kv.writer;

import io.ringloom.framework.annotation.RingloomKvWriterStateHandler;
import io.ringloom.framework.annotation.RingloomServiceComponent;
import io.ringloom.framework.kv.KvWriterStateEvent;

// tag::lease[]
@RingloomServiceComponent
public final class LeaseLog {
    /** Runs on the control thread whenever this service's writer lease changes state. */
    @RingloomKvWriterStateHandler(store = "prices")
    public void onWriterState(KvWriterStateEvent event) {
        System.out.printf("price-writer: lease %s -> %s (epoch %d)%n",
                event.previous(), event.state(), event.writerEpoch());
    }
}
// end::lease[]
