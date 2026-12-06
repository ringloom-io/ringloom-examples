// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics.subscriber;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import java.nio.file.Path;

/** Subscribes to the "trades" topic from the beginning and keeps following it. */
@RingloomApplication(service = "trade-subscriber")
public final class TradeSubscriberApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/trade-subscriber.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            System.out.println("trade-subscriber ready");
            app.awaitShutdown(); // Ctrl+C runs the shutdown hook
        }
    }
}
