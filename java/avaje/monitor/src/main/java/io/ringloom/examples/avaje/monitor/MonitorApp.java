// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.avaje.monitor;

import io.opentelemetry.exporter.logging.LoggingMetricExporter;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.export.PeriodicMetricReader;
import io.ringloom.framework.RingloomApplicationRunner;
import io.ringloom.framework.annotation.RingloomApplication;
import io.ringloom.framework.ioc.avaje.AvajeRingloomBootstrap;
import io.ringloom.framework.metrics.opentelemetry.OpenTelemetryRingloomMetricsBridge;
import java.nio.file.Path;
import java.time.Duration;

/** Counts ticks from "ticker" and exports the count through OpenTelemetry. */
@RingloomApplication(service = "monitor")
public final class MonitorApp {
    public static void main(String[] args) throws Exception {
        Path config = Path.of(args.length > 0 ? args[0] : "config/monitor.yaml");
        // tag::otel[]
        try (RingloomApplicationRunner app = AvajeRingloomBootstrap.fromYaml(config).start();
                SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                        .registerMetricReader(PeriodicMetricReader.builder(LoggingMetricExporter.create())
                                .setInterval(Duration.ofSeconds(1))
                                .build())
                        .build();
                OpenTelemetryRingloomMetricsBridge bridge = OpenTelemetryRingloomMetricsBridge.builder()
                        .meter(meterProvider.get("ringloom-examples-monitor"))
                        .metrics(app.runtime().metrics())
                        .build()) {
            app.runtime().metrics().registerCounter(TickStats.TICKS);
            bridge.registerCounter(TickStats.TICKS);
            System.out.println("monitor ready");
            app.awaitShutdown();
        }
        // end::otel[]
    }
}
