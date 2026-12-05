// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics.publisher;

import io.ringloom.examples.topics.Trade;
import io.ringloom.framework.annotation.RingloomTopicPublish;
import io.ringloom.framework.annotation.RingloomTopicPublisher;
import io.ringloom.framework.topic.ack.AckCallback;
import io.ringloom.service.TopicAckMode;

// tag::publisher[]
/** The annotation processor generates a publisher that appends to the broker's "trades" topic. */
@RingloomTopicPublisher(topic = "trades")
public interface TradesPublisher {
    /**
     * Returns a {@code RingloomStatus}; {@code OK} means the append was accepted. Under
     * {@code REPLICATE_ONCE} the callback later reports whether the broker acknowledged it.
     */
    @RingloomTopicPublish(serializer = "fory", ackMode = TopicAckMode.REPLICATE_ONCE)
    int publish(Trade trade, AckCallback callback, Object userContext);
}
// end::publisher[]
