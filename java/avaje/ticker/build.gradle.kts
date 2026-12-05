// SPDX-License-Identifier: Apache-2.0
plugins {
    id("ringloom.java-service")
}

// tag::avaje[]
dependencies {
    implementation(libs.ringloomIocAvaje)
    annotationProcessor(libs.avajeInjectGenerator) // generates the Avaje wiring at compile time
}
// end::avaje[]

application {
    mainClass = "io.ringloom.examples.avaje.ticker.TickerApp"
}
