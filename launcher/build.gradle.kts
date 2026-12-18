// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.nagisumi.home"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.nagisumi.home"
        minSdk = 33
        targetSdk = 37
        versionCode = 14
        versionName = "0.1.4"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            if (providers.gradleProperty("nagisumiQaIsolation").orNull == "true") {
                applicationIdSuffix = ".qa"
            }
            versionNameSuffix = "-debug"
        }
    }

    // Ship native APKs for supported phones plus a universal APK for direct installation.
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        // Bouncy Castle jars (via core:servers) ship duplicate OSGi manifests.
        resources.pickFirsts += setOf(
            "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
            "META-INF/LICENSE.md", "META-INF/NOTICE.md", "META-INF/LICENSE", "META-INF/NOTICE",
        )
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:contracts"))
    implementation(project(":core:crash"))
    implementation(project(":core:design"))
    implementation(project(":launcher-core"))
    implementation(project(":core:servers"))
    implementation(project(":core:update"))
    implementation(project(":voice:ime"))
    implementation(project(":voice:core"))
    implementation(project(":voice:models"))
    // In-app dictation in drawer search (task 081) uses the same engine and
    // recorder as the voice keyboard, so both ship in release too.
    implementation(project(":voice:asr"))
    implementation(project(":voice:audio"))
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.datastore.preferences)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.okhttp)
    // Installs the hand-written baseline profile (task 100) at first run.
    implementation(libs.androidx.profileinstaller)
    implementation(libs.coroutines.android)
    implementation(libs.compose.icons.extended)
    implementation(libs.compose.material3)
    debugImplementation(libs.haze)
    // Rewrite Bench (task 086) is debug-only; release never links the LLM engine.
    debugImplementation(project(":voice:rewrite"))
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
