// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 Pourya FA
package app.nagisumi.launcher.core

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppOrderingTest {
    @Test
    fun sortTrimsLabelsAndOrdersAccentsWithSecondaryCollator() {
        val apps = listOf(
            app(" zebra ", "com.example.z"),
            app("Éclair", "com.example.e"),
            app("apple", "com.example.a"),
            app("Banana", "com.example.b"),
        )

        val sorted = AppOrdering.sort(apps, Locale.US)

        assertEquals(listOf("apple", "Banana", "Éclair", "zebra"), sorted.map { it.label.trim() })
    }

    @Test
    fun sortIgnoresCaseThenBreaksLabelTiesByPackageName() {
        val apps = listOf(
            app("alpha", "com.zeta"),
            app("Alpha", "com.alpha"),
        )

        val sorted = AppOrdering.sort(apps, Locale.US)

        assertEquals(listOf("com.alpha", "com.zeta"), sorted.map { it.packageName })
    }

    @Test
    fun sortHandlesEmojiLabelsAndEqualCollatorResults() {
        val apps = listOf(
            app("🚀", "com.zeta"),
            app("🚀", "com.alpha"),
        )

        val sorted = AppOrdering.sort(apps, Locale.US)

        assertEquals(listOf("com.alpha", "com.zeta"), sorted.map { it.packageName })
    }

    @Test
    fun visibleIndexFollowsRenamesAndHidingWithoutChangingOriginalEntries() {
        val alpha = app("Alpha", "com.example.alpha")
        val beta = app("Beta", "com.example.beta")
        val zoom = app("Zoom", "com.example.zoom")
        val apps = listOf(alpha, beta, zoom)
        val visible = AppOrdering.visible(
            apps,
            setOf(beta.key),
            mapOf(zoom.key to "Aardvark", alpha.key to "Éclair", beta.key to "Banana"),
            Locale.US,
        )
        assertEquals(listOf(zoom.key, alpha.key), visible.map { it.key })
        assertEquals(listOf('A' to 0, 'E' to 1), LetterIndex.build(visible))
        assertEquals(listOf("Alpha", "Beta", "Zoom"), apps.map { it.label })
        assertEquals(apps, AppOrdering.visible(apps, emptySet(), emptyMap(), Locale.US))
    }

    private fun app(
        label: String,
        packageName: String,
        activityName: String = "$packageName.MainActivity",
        userId: Long = 0,
    ): AppEntry = AppEntry(
        key = AppKey(packageName, activityName, userId),
        label = label,
        packageName = packageName,
        activityName = activityName,
        userId = userId,
        isWorkProfile = userId != 0L,
    )
}
