// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.ticker;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.ioc.avaje.AvajeRingloomBootstrap;
import java.nio.file.Path;

/** Sends a tick to "monitor" ten times a second until stopped. */
@RingloomApplication(service = "ticker")
public final class TickerApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/ticker.yaml");
        // tag::bootstrap[]
        try (RingloomApplicationRunner app = AvajeRingloomBootstrap.fromYaml(config).start()) {
            System.out.println("ticker ready");
            app.awaitShutdown(); // Ctrl+C closes the runtime and the Avaje bean scope
        }
        // end::bootstrap[]
    }
}
