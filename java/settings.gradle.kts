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

include("quickstart:receiver", "quickstart:sender", "verification")
