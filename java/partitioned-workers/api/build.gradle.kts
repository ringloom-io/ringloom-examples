// SPDX-License-Identifier: Apache-2.0
// Generates the SBE codecs for src/main/sbe/ledger.xml: an encoder and a DTO for senders, and a
// decoder flyweight for handlers. The ledger and the sender both depend on this library.
plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

val sbeTool by configurations.creating
val schema = layout.projectDirectory.file("src/main/sbe/ledger.xml")
val generatedSbe = layout.buildDirectory.dir("generated/sources/sbe")

dependencies {
    api(libs.ringloomSerializerSbe)
    sbeTool(libs.sbeTool)
}

// tag::codegen[]
val generateCodecs by tasks.registering(JavaExec::class) {
    inputs.file(schema)
    outputs.dir(generatedSbe)
    classpath = sbeTool
    mainClass = "uk.co.real_logic.sbe.SbeTool"
    jvmArgs("--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED")
    systemProperty("sbe.output.dir", generatedSbe.get().asFile.absolutePath)
    systemProperty("sbe.target.language", "Java")
    systemProperty("sbe.java.generate.interfaces", "true") // the framework's SBE serializer needs them
    systemProperty("sbe.java.generate.dtos", "true")
    systemProperty("sbe.validation.stop.on.error", "true")
    args(schema.asFile.absolutePath)
}

sourceSets.main {
    java.srcDir(generateCodecs)
}
// end::codegen[]
