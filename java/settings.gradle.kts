// SPDX-License-Identifier: Apache-2.0
pluginManagement {
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "ringloom-examples-java"

include("quickstart:receiver", "quickstart:sender")
include("request-response:api", "request-response:quote-service", "request-response:quote-client")
include("topics:api", "topics:publisher", "topics:subscriber")
include("kv-store:api", "kv-store:writer", "kv-store:reader")
include("partitioned-workers:api", "partitioned-workers:ledger", "partitioned-workers:sender")
include("avaje:ticker", "avaje:monitor")
include("verification")
