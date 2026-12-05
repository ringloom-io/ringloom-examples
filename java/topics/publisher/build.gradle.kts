// SPDX-License-Identifier: Apache-2.0
plugins {
    id("ringloom.java-service")
}

dependencies {
    implementation(project(":topics:api"))
    implementation(libs.ringloomSerializerFory)
}

application {
    mainClass = "io.ringloom.examples.topics.publisher.TradePublisherApp"
}
