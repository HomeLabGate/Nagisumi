// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
import com.android.build.api.dsl.ApplicationExtension
import java.util.Properties

// One release signing setup for every APK (launcher, suite apps, packs),
// applied from the root build script. keystore/ is git-ignored and holds
// release.jks + keystore.properties (storeFile, storePassword, keyAlias,
// keyPassword); see docs/RELEASING.md. Without it, assembleRelease still
// builds, just unsigned, so CI can verify release builds with no secrets.
val releaseKeys = rootProject.file("keystore/keystore.properties")
    .takeIf { it.isFile }
    ?.let { file -> Properties().apply { file.inputStream().use { load(it) } } }

if (releaseKeys != null) {
    // Fail at configuration time with a clear message instead of a cryptic
    // signing error halfway through a release build.
    for (key in listOf("storeFile", "storePassword", "keyAlias", "keyPassword")) {
        require(!releaseKeys.getProperty(key).isNullOrBlank()) {
            "keystore/keystore.properties is missing '$key' (see docs/RELEASING.md)"
        }
    }
}

subprojects {
    plugins.withId("com.android.application") {
        extensions.configure<ApplicationExtension> {
            signingConfigs {
                if (releaseKeys != null) {
                    create("release") {
                        storeFile = rootProject.file(
                            "keystore/" + releaseKeys.getProperty("storeFile"),
                        )
                        storePassword = releaseKeys.getProperty("storePassword")
                        keyAlias = releaseKeys.getProperty("keyAlias")
                        keyPassword = releaseKeys.getProperty("keyPassword")
                    }
                }
            }
            buildTypes {
                getByName("release") {
                    isMinifyEnabled = true
                    isShrinkResources = true
                    // A module may add its own proguard-rules.pro; the
                    // default optimized rules always apply.
                    val moduleRules = file("proguard-rules.pro")
                    if (moduleRules.isFile) {
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                            moduleRules,
                        )
                    } else {
                        proguardFiles(
                            getDefaultProguardFile("proguard-android-optimize.txt"),
                        )
                    }
                    if (releaseKeys != null) {
                        signingConfig = signingConfigs.getByName("release")
                    }
                }
            }
        }
    }
}
