// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics.subscriber;

import io.ringloom.examples.topics.Trade;
import io.ringloom.framework.annotation.RingloomServiceComponent;
import io.ringloom.framework.annotation.RingloomTopicHandler;
import io.ringloom.framework.topic.TopicContext;
import io.ringloom.service.RingloomStatus;
import io.ringloom.service.TopicStart;

// tag::handler[]
@RingloomServiceComponent
public final class TradeHandlers {
    private long received;

    /** EARLIEST replays the stored topic first, then delivers new appends as they arrive. */
    @RingloomTopicHandler(topic = "trades", serializer = "fory", start = TopicStart.EARLIEST)
    public int onTrade(Trade trade, TopicContext context) {
        received++;
        System.out.printf("trade-subscriber #%d: trade %d %s %d @ %d%n",
                received, trade.tradeId(), trade.symbol(), trade.quantity(), trade.priceCents());
        return RingloomStatus.OK;
    }
}
// end::handler[]
