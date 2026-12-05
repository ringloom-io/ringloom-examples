// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.quickstart;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import java.nio.file.Path;

// tag::application[]
/** The "greeter" service. The annotation processor generates its message dispatcher. */
@RingloomApplication(service = "greeter")
public final class GreeterApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/greeter.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            System.out.println("greeter ready");
            app.awaitShutdown(); // Ctrl+C runs the shutdown hook, which unregisters the service
        }
    }
}
// end::application[]
