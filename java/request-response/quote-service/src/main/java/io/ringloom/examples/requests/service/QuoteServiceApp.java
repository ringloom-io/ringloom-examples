// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.requests.service;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import java.nio.file.Path;

/** The "quote-service" service: answers {@code QuoteRequest} messages with a {@code Quote}. */
@RingloomApplication(service = "quote-service")
public final class QuoteServiceApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/quote-service.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            System.out.println("quote-service ready");
            app.awaitShutdown(); // Ctrl+C runs the shutdown hook, which unregisters the service
        }
    }
}
