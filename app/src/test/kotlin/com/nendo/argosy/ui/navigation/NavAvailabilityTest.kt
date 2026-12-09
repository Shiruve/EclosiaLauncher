package com.nendo.argosy.ui.navigation

import com.nendo.argosy.data.remote.romm.ServerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavAvailabilityTest {

    @Test
    fun `Cocoon routes own their dock without a second navigation bar`() {
        assertTrue(eclosiaBrowserOwnsDock(Screen.Home.route))
        assertTrue(eclosiaBrowserOwnsDock(Screen.Library.route))
        assertTrue(eclosiaBrowserOwnsDock(Screen.Library.createRoute(platformId = 12)))
        assertTrue(eclosiaBrowserOwnsDock(Screen.Library.route, source = "{source}", filters = "{filters}"))
        assertTrue(eclosiaBrowserOwnsDock(Screen.Library.route, source = "ALL"))
        assertTrue(eclosiaBrowserOwnsDock(Screen.Library.route, source = "", filters = ""))
    }

    @Test
    fun `legacy filtered library and other pages keep shared navigation`() {
        assertFalse(eclosiaBrowserOwnsDock(Screen.Library.route, source = "ROMM"))
        assertFalse(eclosiaBrowserOwnsDock(Screen.Library.route, filters = "favorites"))
        assertFalse(eclosiaBrowserOwnsDock(Screen.Settings.route))
        assertFalse(eclosiaBrowserOwnsDock(null))
    }

    private val syncRoutes = listOf(Screen.SyncMonitor.route, Screen.SaveSync.route)

    @Test
    fun `disabled QuayPass stays out of navigation while RomM save pages remain available`() {
        val availability = NavAvailability(serverState = ServerState.ONLINE, quayPassSupported = false)
        assertFalse(availability.allows(Screen.QuayPass.route))
        assertTrue(NavRing.token(Screen.QuayPass.route) in NavRing.hiddenTokens(availability))
        syncRoutes.forEach { assertTrue(availability.allows(it)) }
        assertTrue(NavAvailability(quayPassSupported = true).allows(Screen.QuayPass.route))
    }

    @Test
    fun `sync pages are hidden without a configured server`() {
        val availability = NavAvailability(serverState = ServerState.NOT_CONFIGURED)

        syncRoutes.forEach { assertFalse(it, availability.allows(it)) }
    }

    @Test
    fun `sync pages stay listed while the server is offline`() {
        val availability = NavAvailability(serverState = ServerState.CONFIGURED_OFFLINE)

        syncRoutes.forEach { assertTrue(it, availability.allows(it)) }
    }

    @Test
    fun `sync pages are listed while the server is online`() {
        val availability = NavAvailability(serverState = ServerState.ONLINE)

        syncRoutes.forEach { assertTrue(it, availability.allows(it)) }
    }

    @Test
    fun `media library follows the media sign-in`() {
        assertFalse(NavAvailability(mediaSignedIn = false).allows(Screen.MediaLibrary.route))
        assertTrue(NavAvailability(mediaSignedIn = true).allows(Screen.MediaLibrary.route))
    }

    @Test
    fun `music follows whether any music source is configured`() {
        assertFalse(NavAvailability(hasMusicSources = false).allows(Screen.Music.route))
        assertTrue(NavAvailability(hasMusicSources = true).allows(Screen.Music.route))
    }

    @Test
    fun `social follows the social connection`() {
        assertFalse(NavAvailability(socialConnected = false).allows(Screen.Social.route))
        assertTrue(NavAvailability(socialConnected = true).allows(Screen.Social.route))
    }

    @Test
    fun `pages with no condition are always listed`() {
        val availability = NavAvailability()

        listOf(Screen.Home.route, Screen.Library.route, Screen.Settings.route)
            .forEach { assertTrue(it, availability.allows(it)) }
    }

    @Test
    fun `hidden tokens are exactly the pages the availability refuses`() {
        val availability = NavAvailability(
            socialConnected = true,
            mediaSignedIn = true,
            hasMusicSources = true,
            serverState = ServerState.NOT_CONFIGURED,
            quayPassSupported = true
        )

        assertEquals(syncRoutes.map { NavRing.token(it) }.toSet(), NavRing.hiddenTokens(availability))
    }
}
