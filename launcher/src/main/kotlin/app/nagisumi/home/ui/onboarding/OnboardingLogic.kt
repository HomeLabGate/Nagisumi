// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.home.ui.onboarding

import app.nagisumi.home.ui.apps.SuiteAppRow

/** The first-run steps, in order. Voice typing is optional (task 080). */
enum class OnboardingStep { WELCOME, SET_HOME, CHOOSE_APPS, VOICE, DONE }

fun OnboardingStep.next(): OnboardingStep =
    OnboardingStep.entries.getOrElse(ordinal + 1) { this }

fun OnboardingStep.previous(): OnboardingStep =
    OnboardingStep.entries.getOrElse(ordinal - 1) { this }

/** Toggles one app in the selection; unselectable rows never change it. */
fun toggleOnboardingSelection(
    selected: Set<String>,
    appId: String,
    selectable: Boolean,
): Set<String> = when {
    !selectable -> selected
    appId in selected -> selected - appId
    else -> selected + appId
}

/** The catalog rows the user picked, in catalog order. */
fun selectedSuiteRows(rows: List<SuiteAppRow>, selected: Set<String>): List<SuiteAppRow> =
    rows.filter { it.app.id in selected }

/** Combined download size of the picked apps, for this device's ABI. */
fun selectedSuiteTotalBytes(rows: List<SuiteAppRow>, selected: Set<String>): Long =
    selectedSuiteRows(rows, selected).sumOf { it.asset?.sizeBytes ?: 0L }
