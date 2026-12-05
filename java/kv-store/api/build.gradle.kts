// SPDX-License-Identifier: Apache-2.0
// The value type stored in the "prices" KV store.
plugins {
    `java-library`
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}
