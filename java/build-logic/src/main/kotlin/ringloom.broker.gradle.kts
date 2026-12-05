// SPDX-License-Identifier: Apache-2.0
// Downloads the RingLoom broker release that matches the Java bindings and runs it.
//
//   ./gradlew ringloomBroker      # foreground broker using config/broker.properties; Ctrl+C stops it
val libs = the<VersionCatalogsExtension>().named("libs")
val ringloomVersion = libs.findVersion("ringloom").get().requiredVersion
val packageName = "ringloom-broker-$ringloomVersion-x86_64-linux"

val downloadRingloomBroker by tasks.registering(DownloadRingloomBroker::class) {
    group = "ringloom"
    description = "Downloads and verifies the RingLoom $ringloomVersion broker release (Linux x86_64)."
    version = ringloomVersion
    sha256 = providers.gradleProperty("ringloom.broker.sha256")
    destination = layout.buildDirectory.dir("ringloom/$packageName")
}

/** Location of the downloaded broker executable; the verification tests use it too. */
val ringloomBrokerBinary = downloadRingloomBroker.flatMap { task ->
    task.destination.file("$packageName/bin/ringloom-broker")
}
extra["ringloomBrokerBinary"] = ringloomBrokerBinary

tasks.register<Exec>("ringloomBroker") {
    group = "ringloom"
    description = "Runs a RingLoom broker in the foreground with config/broker.properties."
    dependsOn(downloadRingloomBroker)
    val config = layout.projectDirectory.file("config/broker.properties").asFile.absolutePath
    val binary = ringloomBrokerBinary
    doFirst { commandLine(binary.get().asFile.absolutePath, "--config", config) }
}
