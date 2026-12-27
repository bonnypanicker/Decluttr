package com.tool.decluttr.presentation.screens.dashboard

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The hero states what archiving can return, so it only belongs on screen once that
 * number is real. Until Usage Access is granted the permission card is the whole top
 * of Discover; the hero appears when the user comes back from approving it.
 */
class DashboardItemPolicyTest {

    @Test
    fun `hero appears once usage access is granted`() {
        assertTrue(
            shouldShowStorageHero(
                hasInstalledApps = true,
                hasUsagePermission = true
            )
        )
    }

    @Test
    fun `hero stays hidden while usage access is missing`() {
        assertFalse(
            shouldShowStorageHero(
                hasInstalledApps = true,
                hasUsagePermission = false
            )
        )
    }

    @Test
    fun `hero needs installed apps to measure`() {
        assertFalse(
            shouldShowStorageHero(
                hasInstalledApps = false,
                hasUsagePermission = true
            )
        )
    }
}
