// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics.subscriber;

import io.ringloom.examples.topics.TradeSerializers;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.serialization.SerializerRegistry;
import java.nio.file.Path;

/** Subscribes to the "trades" topic from the beginning and keeps following it. */
@RingloomApplication(service = "trade-subscriber")
public final class TradeSubscriberApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/trade-subscriber.yaml");
        // tag::bootstrap[]
        SerializerRegistry serializers = TradeSerializers.registry();
        // Framework 0.1.0 does not pass serializers to the generated topic dispatcher; without
        // this line every @RingloomTopicHandler call fails to decode its payload.
        TradeSubscriberApp_RingloomApplication generated = new TradeSubscriberApp_RingloomApplication();
        ((TradeSubscriberApp_RingloomTopicDispatcher) generated.topicDispatcher()).initializeSerializers(serializers);

        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config)
                .generatedApplication(generated)
                .serializerRegistry(serializers)
                .start()) {
            // end::bootstrap[]
            System.out.println("trade-subscriber ready");
            app.awaitShutdown(); // Ctrl+C runs the shutdown hook
        }
    }
}
