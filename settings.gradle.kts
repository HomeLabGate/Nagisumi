// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        exclusiveContent {
            forRepository { maven("https://maven.mozilla.org/maven2/") }
            filter { includeGroup("org.mozilla.geckoview") }
        }
    }
}
rootProject.name = "Nagisumi"
// modules are added by later tasks
include(":apps:feed")
include(":apps:files")
include(":apps:gallery")
include(":apps:music")
include(":apps:nearby")
include(":apps:notes")
include(":apps:office")
include(":apps:player")
// Task 112: keep the experimental native engine out of normal suite builds.
if (providers.gradleProperty("nagisumi.webPreview").orNull == "true") {
    include(":apps:web")
}
include(":core:common")
include(":core:contracts")
include(":core:crash")
include(":core:design")
include(":core:files")
include(":core:media")
include(":core:playback")
include(":core:servers")
include(":core:update")
include(":launcher")
include(":launcher-core")
include(":voice:core")
include(":voice:audio")
include(":voice:asr")
include(":voice:models")
include(":voice:ime")
include(":voice:rewrite")
include(":packs:icons")
include(":packs:wallpapers")
