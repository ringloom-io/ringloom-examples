// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.verification;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Avaje-wired ticker and monitor: the ticker's @RingloomSchedule sends ticks via an injected
 * generated client, the monitor's @RingloomHandler records them in an injected bean backed by a
 * native RingLoom counter, its @RingloomSchedule prints progress, and OpenTelemetry exports the
 * counter.
 */
class AvajeMetricsTest extends SampleTest {
    private static final Pattern REPORT = Pattern.compile("monitor: last-tick=(\\d+) in-order=(true|false)");
    private static final Pattern OTEL_METRIC =
            Pattern.compile("name=monitor\\.ticks\\b.*value=(\\d+)");

    @Test
    void scheduledTicksAreInjectedCountedAndExportedToOpenTelemetry() throws Exception {
        Process broker = startBroker();
        Process monitor = start("monitor", installed("avaje/monitor"),
                copyConfig("avaje/monitor/config/monitor.yaml"));
        await(() -> log("monitor").contains("monitor ready"), "monitor registration");

        Process ticker = start("ticker", installed("avaje/ticker"),
                copyConfig("avaje/ticker/config/ticker.yaml"));
        await(() -> log("ticker").contains("ticker ready"), "ticker registration");

        await(() -> log("ticker").contains("ticker: sent=10 "), "ticker sending 10 ticks");
        await(() -> maxReportedTick() >= 10, "monitor scheduled report with at least 10 ticks");
        await(() -> maxExportedMetricValue() >= 10, "OpenTelemetry export of monitor.ticks >= 10");

        String monitorLog = log("monitor");
        assertTrue(lines("monitor", "monitor: last-tick=").stream().allMatch(l -> l.contains("in-order=true")),
                "every scheduled report should be in order\n" + monitorLog);
        assertTrue(broker.isAlive() && monitor.isAlive() && ticker.isAlive(), "all processes stay running");
        System.out.printf("PASS java-avaje-metrics: reported-tick=%d otel-monitor-ticks=%d%n",
                maxReportedTick(), maxExportedMetricValue());
    }

    private long maxReportedTick() {
        long max = 0;
        for (String line : lines("monitor", "monitor: last-tick=")) {
            Matcher m = REPORT.matcher(line);
            if (m.find() && "true".equals(m.group(2))) {
                max = Math.max(max, Long.parseLong(m.group(1)));
            }
        }
        return max;
    }

    private long maxExportedMetricValue() {
        long max = 0;
        for (String line : log("monitor").lines().toList()) {
            Matcher m = OTEL_METRIC.matcher(line);
            if (m.find()) {
                max = Math.max(max, Long.parseLong(m.group(1)));
            }
        }
        return max;
    }
}
