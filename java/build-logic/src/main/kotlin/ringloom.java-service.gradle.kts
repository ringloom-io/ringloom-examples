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
    applicationDefaultJvmArgs = listOf(
        // ringloom-java-bindings calls the bundled native library through the FFM API.
        "--enable-native-access=ALL-UNNAMED",
        // The framework's KV runtime uses Agrona queues, which need jdk.internal.misc.Unsafe.
        "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
    )
}

tasks.named<JavaExec>("run") {
    // Services load config/*.yaml relative to their project directory.
    workingDir = projectDir
}
