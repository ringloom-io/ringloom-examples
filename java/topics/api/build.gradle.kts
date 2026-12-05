// SPDX-License-Identifier: Apache-2.0
// The message type shared by the topic publisher and subscriber, and its Fory registration.
plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    api(libs.ringloomFrameworkCore)
    api(libs.ringloomSerializerFory)
}
