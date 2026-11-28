package com.veyra.vpn.data.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class InstalledAppsLoaderTest {

    private fun entry(pkg: String, label: String = pkg) =
        InstalledAppsLoader.AppEntry(packageName = pkg, label = label)

    @Test
    fun `filters self, blanks and duplicates and sorts by label`() {
        val apps = listOf(
            entry("com.zed.app", "Zed"),
            entry("com.veyra.vpn", "Veyra"),
            entry("com.alpha.app", "alpha"),
            entry("com.beta.app", "Beta"),
            entry("com.alpha.app", "Alpha (again)"),
            entry("", "blank package"),
        )
        val result = InstalledAppsLoader.filterAndSort(apps, ownPackage = "com.veyra.vpn")
        assertEquals(listOf("com.alpha.app", "com.beta.app", "com.zed.app"), result.map { it.packageName })
        assertEquals("alpha", result[0].label)
        assertFalse(result.any { it.packageName == "com.veyra.vpn" })
    }

    @Test
    fun `label falls back to package when blank is handled by loader, sort is stable`() {
        val apps = listOf(
            entry("com.b", "bbb"),
            entry("com.a", "aaa"),
        )
        val result = InstalledAppsLoader.filterAndSort(apps, ownPackage = "com.veyra.vpn")
        assertEquals(listOf("aaa", "bbb"), result.map { it.label })
    }
}
