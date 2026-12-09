// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "app.nagisumi.voice.rewrite"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 33
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":voice:core"))
    implementation(libs.coroutines.core)
    implementation(libs.onnxruntime.android)
    implementation(libs.onnxruntime.genai.android)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
}
