package com.nendo.argosy.ui.screens.eclosia

import androidx.activity.compose.setContent
import androidx.compose.ui.test.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.nendo.argosy.ArgosyActivity
import com.nendo.argosy.DualScreenManagerHolder
import com.nendo.argosy.data.local.entity.GameEntity
import com.nendo.argosy.data.local.entity.PlatformEntity
import com.nendo.argosy.data.model.GameSource
import com.nendo.argosy.ui.input.GamepadEvent
import com.nendo.argosy.ui.input.GamepadInput
import com.nendo.argosy.ui.theme.ALauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EclosiaDetailHostTest {
    @get:Rule val compose = createAndroidComposeRule<ArgosyActivity>()

    @After fun restoreScenarioLaunchIntent() {
        val activity = compose.activity
        compose.runOnUiThread {
            activity.intent = android.content.Intent.makeMainActivity(
                android.content.ComponentName(activity, ArgosyActivity::class.java)
            )
        }
    }

    @Test fun detailLoadsInIndependentNavigationAndBackReleasesInput() {
        compose.waitUntil(30_000) { DualScreenManagerHolder.instance != null }
        val manager = requireNotNull(DualScreenManagerHolder.instance)
        val gameId = runBlocking(Dispatchers.IO) {
            val platform = manager.platformRepository.getAllPlatforms().firstOrNull()
                ?: PlatformEntity(999990, "gba", name = "QA", shortName = "QA", romExtensions = "gba")
                    .also { manager.platformRepository.insert(it) }
            manager.gameRepository.insert(GameEntity(
                platformId = platform.id, platformSlug = platform.slug,
                title = "Eclosia Detail QA", sortTitle = "Eclosia Detail QA",
                localPath = null, rommId = null, igdbId = null, source = GameSource.LOCAL_ONLY
            ))
        }
        try {
            compose.runOnUiThread {
                (manager.eclosiaDetailGameId as MutableStateFlow<Long?>).value = gameId
                compose.activity.setContent {
                    ALauncherTheme { EclosiaDetailHost(gameId) }
                }
            }
            compose.waitUntil(30_000) {
                compose.onAllNodes(androidx.compose.ui.test.hasText("Eclosia Detail QA"))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Eclosia Detail QA").assertIsDisplayed()
            val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
            java.io.File(context.getExternalFilesDir("qa"), "detail.png").outputStream().use {
                compose.onRoot().captureToImage().asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
            compose.runOnIdle {
                assertNotNull(manager.eclosiaDetailInput)
                manager.eclosiaDetailInput?.invoke(GamepadInput(GamepadEvent.Back))
            }
            compose.waitUntil(10_000) { manager.eclosiaDetailGameId.value == null }
            assertNull(manager.eclosiaDetailGameId.value)
        } finally {
            compose.runOnUiThread { manager.closeEclosiaDetail() }
            runBlocking(Dispatchers.IO) { manager.gameRepository.delete(gameId) }
        }
    }
    @Test fun screenScraperCredentialCanBeSavedAndClearedFromSettings() {
        lateinit var settings: com.nendo.argosy.ui.screens.settings.SettingsViewModel
        val dispatcher = com.nendo.argosy.ui.input.InputDispatcher()
        dispatcher.setCurrentRoute(com.nendo.argosy.ui.navigation.Screen.Settings.route)
        compose.runOnUiThread {
            compose.activity.setContent {
                ALauncherTheme {
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.nendo.argosy.ui.input.LocalInputDispatcher provides dispatcher,
                        com.nendo.argosy.ui.input.LocalModalPresence provides dispatcher
                    ) {
                        settings = androidx.hilt.navigation.compose.hiltViewModel()
                        com.nendo.argosy.ui.screens.settings.SettingsScreen(
                            onBack = {}, initialSection = "METADATA_PROVIDERS", viewModel = settings
                        )
                    }
                }
            }
        }
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val field = context.getString(com.nendo.argosy.R.string.settings_ss_dev_id)
        compose.waitUntil(30_000) { compose.onAllNodes(androidx.compose.ui.test.hasText(field)).fetchSemanticsNodes().isNotEmpty() }
        org.junit.Assume.assumeTrue("A test must not replace stored credentials", settings.uiState.value.metadataProviders.screenScraperFields.isEmpty())
        compose.onNodeWithText(field).performScrollTo().performClick()
        compose.onNode(hasSetTextAction()).performTextInput("qa-developer")
        compose.onNodeWithText(context.getString(com.nendo.argosy.R.string.settings_metadata_igdb_editor_save)).performClick()
        compose.waitUntil(10_000) { "devid" in settings.uiState.value.metadataProviders.screenScraperFields }
        compose.onNodeWithText(field).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(com.nendo.argosy.R.string.settings_metadata_igdb_editor_clear)).performClick()
        compose.waitUntil(10_000) { settings.uiState.value.metadataProviders.screenScraperFields.isEmpty() }
    }

    @Test fun leavingAPlatformFolderRestoresThatPlatform() {
        compose.waitUntil(30_000) { DualScreenManagerHolder.instance != null }
        val manager = requireNotNull(DualScreenManagerHolder.instance)
        val platforms = listOf(
            PlatformEntity(999991, "gba", name = "QA Platform One", shortName = "QA One", romExtensions = "gba", sortOrder = 1000, gameCount = 1),
            PlatformEntity(999992, "psp", name = "QA Platform Two", shortName = "QA Two", romExtensions = "iso", sortOrder = 1001, gameCount = 1)
        )
        val fixtureDirectory = java.io.File(compose.activity.filesDir, "qa-folder-roms").apply { mkdirs() }
        val gameIds = runBlocking(Dispatchers.IO) {
            platforms.map { platform ->
                val previous = manager.platformRepository.getById(platform.id)
                require(previous == null || previous.name == platform.name)
                manager.platformRepository.insert(platform)
                val rom = java.io.File(fixtureDirectory, "${platform.id}.rom").apply { writeBytes(byteArrayOf(0)) }
                manager.gameRepository.insert(GameEntity(
                    platformId = platform.id, platformSlug = platform.slug,
                    title = "QA Folder Game ${platform.id}", sortTitle = "QA Folder Game ${platform.id}",
                    localPath = rom.absolutePath, rommId = null, igdbId = null, source = GameSource.LOCAL_ONLY
                ))
            }
        }
        var browser: EclosiaBrowserViewModel? = null
        val dispatcher = com.nendo.argosy.ui.input.InputDispatcher()
        dispatcher.setCurrentRoute(com.nendo.argosy.ui.navigation.Screen.ROUTE_HOME)
        try {
            compose.runOnUiThread {
                compose.activity.setContent {
                    ALauncherTheme {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.nendo.argosy.ui.input.LocalInputDispatcher provides dispatcher,
                            com.nendo.argosy.ui.input.LocalModalPresence provides dispatcher
                        ) {
                            val model: EclosiaBrowserViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                            browser = model
                            EclosiaBrowserScreen(
                                onGameSelect = {}, onSearch = {}, onDownloads = {},
                                onSettings = {}, onDrawerToggle = {}, viewModel = model
                            )
                        }
                    }
                }
            }
            compose.waitUntil(30_000) { browser?.state?.value?.tiles?.any { it.id == 999992L } == true }
            val model = requireNotNull(browser)
            compose.onNodeWithContentDescription("QA Platform Two").performClick()
            compose.waitUntil(10_000) { model.state.value.platformId == 999992L }
            compose.waitForIdle()
            compose.onNodeWithContentDescription("QA Folder Game 999992").assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitUntil(10_000) {
                model.state.value.platformId == null &&
                    model.state.value.tiles.getOrNull(model.focus.value)?.id == 999992L
            }
            compose.onNodeWithContentDescription("QA Platform Two").assertIsDisplayed()
        } finally {
            runBlocking(Dispatchers.IO) { gameIds.forEach { manager.gameRepository.delete(it) } }
            fixtureDirectory.listFiles()?.forEach { it.delete() }
            fixtureDirectory.delete()
        }
    }

}
