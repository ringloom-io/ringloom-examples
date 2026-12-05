// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.ledger;

import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.RingloomBootstrap;
import io.ringloom.framework.annotation.RingloomApplication;
import java.nio.file.Path;

/** The "ledger" service. Its YAML selects partitioned-worker execution. */
@RingloomApplication(service = "ledger")
public final class LedgerApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/ledger.yaml");
        try (RingloomApplicationRunner app = RingloomBootstrap.fromYaml(config).start()) {
            System.out.println("ledger ready");
            app.awaitShutdown(); // Ctrl+C runs the shutdown hook
        }
    }
}
