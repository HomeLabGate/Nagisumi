// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.nagisumi.player"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "app.nagisumi.player"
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

    // Match the launcher so direct installs can use a native or universal APK.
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
        buildConfig = true
    }

    packaging {
        // The Bouncy Castle jars ship duplicate license metadata.
        resources.excludes += "META-INF/LICENSE.md"
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:contracts"))
    implementation(project(":core:crash"))
    implementation(project(":core:design"))
    implementation(project(":core:files"))
    implementation(project(":core:media"))
    implementation(project(":core:playback"))
    implementation(project(":core:servers"))
    implementation(libs.androidx.activity.compose)
    // Activity Result permission callbacks require Fragment 1.3 or newer.
    implementation(libs.androidx.fragment)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.haze)
    implementation(libs.okhttp)
    implementation(libs.room.runtime)
    implementation(libs.datastore.preferences)
    implementation(libs.coil.compose)
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.ui)
    implementation(libs.media3.datasource)
    implementation(libs.nanohttpd)
    implementation(libs.libvlc)
    implementation(libs.coroutines.android)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
}
