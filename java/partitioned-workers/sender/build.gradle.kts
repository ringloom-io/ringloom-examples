// SPDX-License-Identifier: Apache-2.0
plugins {
    id("ringloom.java-service")
}

dependencies {
    implementation(project(":partitioned-workers:api"))
}

application {
    mainClass = "io.ringloom.examples.ledger.sender.DepositSenderApp"
}
