// SPDX-License-Identifier: Apache-2.0
// Conventions for a RingLoom Framework for Java service: JDK 25, the framework and its
// annotation processor from Maven Central, and the JVM flag the native bindings need.
plugins {
    application
}

val libs = the<VersionCatalogsExtension>().named("libs")
fun lib(alias: String) = libs.findLibrary(alias).get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    implementation(lib("ringloomFrameworkCore"))
    implementation(lib("ringloomFrameworkYaml"))
    annotationProcessor(lib("ringloomFrameworkCore"))
    annotationProcessor(lib("ringloomFrameworkProcessor"))
    runtimeOnly(lib("slf4jSimple"))
}

application {
    // ringloom-java-bindings calls the bundled native library through the FFM API.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.named<JavaExec>("run") {
    // Services load config/*.yaml relative to their project directory.
    workingDir = projectDir
}
