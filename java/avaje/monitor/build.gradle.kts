// SPDX-License-Identifier: Apache-2.0
plugins {
    id("ringloom.java-service")
}

dependencies {
    implementation(libs.ringloomIocAvaje)
    annotationProcessor(libs.avajeInjectGenerator)
    // tag::otel[]
    implementation(libs.ringloomMetricsOpentelemetry)
    implementation(platform(libs.opentelemetryBom))
    implementation(libs.opentelemetrySdk)
    implementation(libs.opentelemetryExporterLogging) // prints metrics; use OTLP in production
    // end::otel[]
}

application {
    mainClass = "io.ringloom.examples.avaje.monitor.MonitorApp"
}
