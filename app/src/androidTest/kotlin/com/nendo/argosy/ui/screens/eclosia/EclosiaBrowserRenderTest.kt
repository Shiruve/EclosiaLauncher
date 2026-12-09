package com.nendo.argosy.ui.screens.eclosia

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EclosiaBrowserRenderTest {
    @get:Rule val compose = createComposeRule()

    @Test fun platformFoldersRenderAndOpenWithTouch() {
        var opened = -1
        val platforms = listOf("switch" to "Nintendo Switch", "n3ds" to "Nintendo 3DS",
            "nds" to "Nintendo DS", "gba" to "Game Boy Advance", "psx" to "PlayStation",
            "ps2" to "PlayStation 2", "psp" to "PlayStation Portable", "gc" to "GameCube")
        val tiles = platforms.mapIndexed { i, (slug, name) ->
            val base = "file:///android_asset/eclosia/platforms/$slug"
            EclosiaTile(i.toLong(), name, "$base/icon.png", "$base/hero.png", "$base/logo.png", count = 12 + i)
        }
        compose.setContent {
            MaterialTheme {
                EclosiaBrowserContent(EclosiaBrowserState(tiles, loading = false), 0, null,
                    openTile = { opened = it }, openDock = {})
            }
        }
        compose.onNodeWithContentDescription("Nintendo 3DS").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(1, opened) }
        // Coil completes independently of the Compose idling resource.
        Thread.sleep(2000)
        compose.waitForIdle()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir("qa"), "platforms.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun fourRowsScrollHorizontally() {
        val tiles = (0 until 80).map { EclosiaTile(it.toLong(), "Folder $it") }
        compose.setContent {
            MaterialTheme { EclosiaBrowserContent(EclosiaBrowserState(tiles, rows = 4, loading = false), 0, null,
                openTile = {}, openDock = {}) }
        }
        val first = compose.onNode(hasContentDescription("Folder 0") and hasAnyAncestor(hasScrollToIndexAction())).fetchSemanticsNode().boundsInRoot
        val second = compose.onNode(hasContentDescription("Folder 1") and hasAnyAncestor(hasScrollToIndexAction())).fetchSemanticsNode().boundsInRoot
        val nextColumn = compose.onNode(hasContentDescription("Folder 4") and hasAnyAncestor(hasScrollToIndexAction())).fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertEquals(first.left, second.left, 1f)
        org.junit.Assert.assertTrue(second.top > first.top)
        org.junit.Assert.assertTrue(nextColumn.left > first.left)
        org.junit.Assert.assertEquals(first.top, nextColumn.top, 1f)
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(79)
        compose.onNode(hasContentDescription("Folder 79") and hasAnyAncestor(hasScrollToIndexAction())).assertIsDisplayed()
    }

    @Test fun threeRowsUseTheConfiguredGrid() {
        val tiles = (0 until 8).map { EclosiaTile(it.toLong(), "Configured $it") }
        compose.setContent {
            MaterialTheme { EclosiaBrowserContent(EclosiaBrowserState(tiles, rows = 3, loading = false), 0, null,
                openTile = {}, openDock = {}) }
        }
        val first = compose.onNodeWithContentDescription("Configured 0").fetchSemanticsNode().boundsInRoot
        val third = compose.onNodeWithContentDescription("Configured 2").fetchSemanticsNode().boundsInRoot
        val next = compose.onNodeWithContentDescription("Configured 3").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(third.top > first.top)
        org.junit.Assert.assertEquals(first.top, next.top, 1f)
        org.junit.Assert.assertTrue(next.left > first.left)
    }

    @Test fun platformHeroAndLogoRenderAsAnUpperStage() {
        val base = "file:///android_asset/eclosia/platforms/switch"
        compose.setContent {
            MaterialTheme { EclosiaStage(EclosiaTile(0, "Nintendo Switch", "$base/icon.png", "$base/hero.png", "$base/logo.png")) }
        }
        Thread.sleep(2000)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Nintendo Switch").assertIsDisplayed()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        File(context.getExternalFilesDir("qa"), "upper-stage.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun displayRecoveryIsRememberedAcrossStoreInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("argosy_session_state", android.content.Context.MODE_PRIVATE)
        val key = "eclosia_display_recovery_version"
        val previous = prefs.all[key] as? Int
        prefs.edit().remove(key).commit()
        try {
            org.junit.Assert.assertTrue(com.nendo.argosy.data.preferences.SessionStateStore(context).claimEclosiaDisplayRecovery())
            org.junit.Assert.assertFalse(com.nendo.argosy.data.preferences.SessionStateStore(context).claimEclosiaDisplayRecovery())
        } finally {
            val editor = prefs.edit()
            if (previous == null) editor.remove(key) else editor.putInt(key, previous)
            editor.commit()
        }
    }

    @Test fun applicationsHaveTheirOwnDockDestination() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var destination = -1
        compose.setContent {
            MaterialTheme { EclosiaBrowserContent(EclosiaBrowserState(loading = false), 0, null,
                openTile = {}, openDock = { destination = it }) }
        }
        compose.onNodeWithContentDescription(context.getString(com.nendo.argosy.R.string.library_apps_title)).performClick()
        compose.runOnIdle { assertEquals(BrowserSection.APPS.ordinal, destination) }
    }

    @Test fun emptyLibraryKeepsSettingsAndSearchAvailable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        var destination = -1
        compose.setContent {
            MaterialTheme { EclosiaBrowserContent(EclosiaBrowserState(loading = false), 0, null,
                openTile = {}, openDock = { destination = it }) }
        }
        compose.onNodeWithContentDescription(context.getString(com.nendo.argosy.R.string.eclosia_settings)).performClick()
        compose.runOnIdle { assertEquals(6, destination) }
        compose.onNodeWithContentDescription(context.getString(com.nendo.argosy.R.string.eclosia_search)).assertIsDisplayed()
    }
}
