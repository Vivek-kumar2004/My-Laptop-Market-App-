package com.mylaptopmarket.update

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUpdatePolicyTest {
    private val config = AppUpdateConfig(
        androidLatestVersion = "1.1.22",
        androidMinimumVersion = "1.1.0",
        iosLatestVersion = "1.1.23",
        iosMinimumVersion = "1.1.0",
    )

    @Test
    fun comparesVersionsNumerically() {
        assertEquals(-1, compareAppVersions("1.1.9", "1.1.22"))
        assertEquals(0, compareAppVersions("1.1.22", "1.1.22"))
        assertEquals(1, compareAppVersions("1.2.0", "1.1.22"))
        assertEquals(0, compareAppVersions("1.1", "1.1.0"))
    }

    @Test
    fun currentVersionShowsNothing() {
        val decision = decideAppUpdate(
            installed = "1.1.22",
            config = config,
            platform = "android",
            store = StoreAvailability(available = true, storeVersion = "1.1.22", checked = true),
        )
        assertEquals(AppUpdateDecision.None, decision)
    }

    @Test
    fun optionalWhenNewerStoreBuildExists() {
        val decision = decideAppUpdate(
            installed = "1.1.21",
            config = config,
            platform = "android",
            store = StoreAvailability(available = true, storeVersion = "1.1.22", checked = true),
        )
        assertEquals(AppUpdateDecision.Optional, decision)
    }

    @Test
    fun mandatoryRequiresForceMinimumAndStore() {
        val forced = config.copy(androidForceUpdate = true)
        assertEquals(
            AppUpdateDecision.Mandatory,
            decideAppUpdate(
                installed = "1.0.0",
                config = forced,
                platform = "android",
                store = StoreAvailability(available = true, storeVersion = "1.1.22", checked = true),
            ),
        )
        assertEquals(
            AppUpdateDecision.Optional,
            decideAppUpdate(
                installed = "1.0.0",
                config = config,
                platform = "android",
                store = StoreAvailability(available = true, storeVersion = "1.1.22", checked = true),
            ),
        )
    }

    @Test
    fun neverBlocksOnOfflineInvalidOrMissingStore() {
        val forced = config.copy(androidForceUpdate = true)
        assertEquals(
            AppUpdateDecision.None,
            decideAppUpdate("1.0.0", forced, "android", StoreAvailability(checked = false)),
        )
        assertEquals(
            AppUpdateDecision.None,
            decideAppUpdate("1.0.0", forced, "android", StoreAvailability(available = false, checked = true)),
        )
        assertEquals(
            AppUpdateDecision.None,
            decideAppUpdate("1.0.0", forced.copy(androidLatestVersion = "beta"), "android", StoreAvailability(true, "1.1.22", true)),
        )
        assertEquals(
            AppUpdateDecision.None,
            decideAppUpdate("1.0.0", forced.copy(updatesEmergencyDisabled = true), "android", StoreAvailability(true, "1.1.22", true)),
        )
    }

    @Test
    fun reminderWaitsConfiguredHours() {
        assertTrue(reminderDue("", 0L, "1.1.22", 24, 1_000L))
        assertFalse(reminderDue("1.1.22", 1_000L, "1.1.22", 24, 1_000L + 60_000L))
        assertTrue(reminderDue("1.1.22", 1_000L, "1.1.22", 24, 1_000L + 24L * 60L * 60L * 1000L))
        assertTrue(reminderDue("1.1.21", 1_000L, "1.1.22", 24, 2_000L))
    }
}
