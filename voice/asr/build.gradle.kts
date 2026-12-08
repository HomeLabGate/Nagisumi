// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.nagisumi.voice.asr"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    ndkVersion = "27.2.12479018"

    defaultConfig {
        minSdk = 33

        // On-device engine: tinyasr (native/tinyasr, Rust) behind a small JNI layer
        // (src/main/cpp). minSdk 33 needs only 64-bit ABIs.
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }

    // Builds libnagisumi_asr.so with CMake, which runs cargo for each ABI. Needs Rust
    // and its Android targets (see README, Build). -Pnagisumi.skipNative=true builds
    // without it; the on-device engine then reports itself unavailable.
    if (providers.gradleProperty("nagisumi.skipNative").orNull != "true") {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
                version = "3.22.1"
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            all { test ->
                // Optional: real tinyasr JNI smoke test on the host
                // (see scripts/asr-host-smoke.sh); skipped without these properties.
                System.getProperty("nagisumi.asr.hostLibDir")?.let {
                    test.systemProperty("java.library.path", it)
                    test.systemProperty(
                        "nagisumi.asr.models",
                        System.getProperty("nagisumi.asr.models") ?: "",
                    )
                    test.systemProperty(
                        "nagisumi.asr.wav",
                        System.getProperty("nagisumi.asr.wav") ?: "",
                    )
                }
            }
        }
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":voice:audio"))
    implementation(project(":voice:core"))
    implementation(libs.okhttp)
    implementation(libs.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    testImplementation(project(":voice:models"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
