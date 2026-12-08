// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
// Portions from Dewtype (GPL-3.0-or-later), see NOTICE
// JNI bridge between app.nagisumi.voice.asr.TinyAsrNative and the tinyasr C API
// (native/tinyasr/include/tinyasr.h). Only nativeVersion for now; the load/transcribe
// functions arrive with the JNI bindings task.
#include <jni.h>
#include "tinyasr.h"

JNIEXPORT jint JNICALL Java_app_nagisumi_voice_asr_TinyAsrNative_nativeVersion(JNIEnv *env,
                                                                               jclass cls) {
    (void) env; (void) cls;
    return (jint) tinyasr_version();
}
