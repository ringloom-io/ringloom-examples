// SPDX-License-Identifier: Apache-2.0
// Runs the samples the way the README does — broker, then services as separate
// processes — against a fresh workspace, and checks their output.
plugins {
    java
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    testImplementation(platform(libs.junitBom))
    testImplementation(libs.junitJupiter)
    testRuntimeOnly(libs.junitPlatformLauncher)
}

val samples = listOf(
    ":quickstart:receiver",
    ":quickstart:sender",
    ":request-response:quote-service",
    ":request-response:quote-client",
    ":topics:publisher",
    ":topics:subscriber",
    ":kv-store:writer",
    ":kv-store:reader",
    ":partitioned-workers:ledger",
    ":partitioned-workers:sender",
    ":avaje:ticker",
    ":avaje:monitor",
)

@Suppress("UNCHECKED_CAST")
val brokerBinary = rootProject.extra["ringloomBrokerBinary"] as Provider<RegularFile>

tasks.test {
    useJUnitPlatform()
    dependsOn(":downloadRingloomBroker")
    samples.forEach { dependsOn("$it:installDist") }
    // The samples always run for real; never report a cached result.
    outputs.upToDateWhen { false }
    testLogging {
        showStandardStreams = true
        events("passed", "failed")
    }
    systemProperty("examples.root", rootDir.absolutePath)
    systemProperty("ringloom.broker", brokerBinary.get().asFile.absolutePath)
}
