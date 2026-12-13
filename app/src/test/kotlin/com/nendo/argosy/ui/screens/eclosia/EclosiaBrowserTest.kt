package com.nendo.argosy.ui.screens.eclosia

import com.nendo.argosy.data.local.entity.toResolvedArt

import com.nendo.argosy.data.emulator.PeanutsFrontendEntry
import com.nendo.argosy.data.emulator.PeanutsNative
import org.junit.Assert.*
import org.junit.Test

class EclosiaBrowserTest {
    @Test fun `shortcut identity is per package and id and is safe as an icon filename`() {
        val key = com.nendo.argosy.data.repository.shortcutKey("cyou.joiplay.joiplay", "game/../1")
        assertTrue(key.matches(Regex("[0-9a-f]{64}")))
        assertEquals(key, com.nendo.argosy.data.repository.shortcutKey("cyou.joiplay.joiplay", "game/../1"))
        assertNotEquals(key, com.nendo.argosy.data.repository.shortcutKey("other.app", "game/../1"))
        assertNotEquals(key, com.nendo.argosy.data.repository.shortcutKey("cyou.joiplay.joiplay", "2"))
    }
    @Test fun `only documented Peanuts shortcut ids link to RomM entries`() {
        assertEquals("0100123456780000", com.nendo.argosy.data.repository.peanutsShortcutTitleId(PeanutsNative.PACKAGE, "game-0100123456780000"))
        assertNull(com.nendo.argosy.data.repository.peanutsShortcutTitleId("other.app", "game-0100123456780000"))
        assertNull(com.nendo.argosy.data.repository.peanutsShortcutTitleId(PeanutsNative.PACKAGE, "Game title"))
        assertNull(com.nendo.argosy.data.repository.peanutsShortcutTitleId(PeanutsNative.PACKAGE, "game-010012345678ZZZZ"))
    }
    @Test fun `focus remains valid with empty library and across wrap boundaries`() {
        assertEquals(0, browserFocus(0, -4, 0))
        assertEquals(6, browserFocus(0, -1, 7))
        assertEquals(0, browserFocus(6, 1, 7))
        assertEquals(2, browserFocus(6, 3, 7))
    }
    @Test fun `shoulders include applications and wrap in both directions`() {
        assertEquals(6, browserSection(0, -1))
        assertEquals(BrowserSection.APPS.ordinal, browserSection(2, 1))
        assertEquals(4, browserSection(3, 1))
        assertEquals(0, browserSection(6, 1))
    }
    @Test fun `horizontal navigation preserves row and handles partial columns`() {
        assertEquals(6, browserHorizontalFocus(2, 1, 10, 4))
        assertEquals(9, browserHorizontalFocus(6, 1, 10, 4))
        assertEquals(0, browserHorizontalFocus(8, 1, 10, 4))
        assertEquals(8, browserHorizontalFocus(0, -1, 10, 4))
        assertEquals(0, browserHorizontalFocus(0, 1, 0, 4))
    }
    @Test fun `Thor control uses the smaller internal panel regardless of display order`() {
        val upper = com.nendo.argosy.domain.model.ScreenSpec("upper", 1920, 1080, true)
        val lower = com.nendo.argosy.domain.model.ScreenSpec("lower", 1240, 1080, true)
        for (screens in listOf(listOf(upper, lower), listOf(lower, upper))) {
            val layout = com.nendo.argosy.domain.model.ScreenLayout.defaultFor(screens)
            assertEquals("lower", layout.primaryKey)
            assertEquals("upper", layout.presentationKey)
        }
    }
    @Test fun `platform aliases use the packaged folder artwork`() {
        assertEquals("n3ds", platformAssetSlug("3ds"))
        assertEquals("genesis", platformAssetSlug("megadrive"))
        assertEquals("psx", platformAssetSlug("ps1"))
        assertEquals("android", platformAssetSlug("androidapps"))
        assertNull(platformAssetSlug("unrecognized-platform"))
    }
    private val marker = "Peanuts Native ${PeanutsNative.PACKAGE}"

    @Test fun `entry identifies the base application independently of its filename`() {
        assertEquals("0100123456780000", PeanutsFrontendEntry.parse("$marker\n0100123456780800\n"))
        assertEquals("0100123456780000", PeanutsFrontendEntry.parse("$marker\r\n0100123456780000\r\n"))
    }
    @Test fun `invalid and foreign entries do not become installed games`() {
        assertNull(PeanutsFrontendEntry.parse("Peanuts Native other.app\n0100123456780000\n"))
        assertNull(PeanutsFrontendEntry.parse("$marker\ninvalid\n"))
        assertNull(PeanutsFrontendEntry.parse("$marker\n0400123456780000\n"))
        assertNull(PeanutsFrontendEntry.parse("$marker\n0100123456780000\n" + "x".repeat(512)))
    }
    @Test fun `native frontend entries reuse the RomM library identity`() {
        val id = "0100123456780000"
        val pkg = com.nendo.argosy.data.emulator.SwitchPackage(id,
            com.nendo.argosy.data.emulator.NativeBuildApp.PEANUTS,
            com.nendo.argosy.data.emulator.SwitchPackage.Kind.BUILD, false)
        val files = listOf("First.nutshell", "Second.nutshell").map {
            com.nendo.argosy.data.scanner.SwitchScanFile(java.io.File(it), "switch", pkg)
        }
        val invalid = com.nendo.argosy.data.scanner.SwitchScanPlanner.plan(listOf(
            com.nendo.argosy.data.scanner.SwitchScanFile(java.io.File("Invalid.nutshell"), "switch", null)
        ), emptySet())
        assertTrue(invalid.single() is com.nendo.argosy.data.scanner.SwitchScanEntry.Skip)
        val linked = com.nendo.argosy.data.scanner.SwitchScanPlanner.plan(files, setOf(id))
        assertTrue(linked.all { it is com.nendo.argosy.data.scanner.SwitchScanEntry.Skip })
        val standalone = com.nendo.argosy.data.scanner.SwitchScanPlanner.plan(files, emptySet())
        assertEquals(1, standalone.count { it is com.nendo.argosy.data.scanner.SwitchScanEntry.Game })
    }
    @Test fun `controller columns follow a three row configuration`() {
        assertEquals(5, browserHorizontalFocus(2, 1, 8, 3))
        assertEquals(7, browserHorizontalFocus(5, 1, 8, 3))
        assertEquals(0, browserHorizontalFocus(6, 1, 8, 3))
    }
    @Test fun `preference constructors fit the Android DEX invocation register budget`() {
        val constructors = com.nendo.argosy.data.preferences.UserPreferences::class.java.declaredConstructors
        for (constructor in constructors) {
            val registers = constructor.parameterTypes.fold(1) { count, type ->
                count + if (type == java.lang.Long.TYPE || type == java.lang.Double.TYPE) 2 else 1
            }
            assertTrue("Preference constructor needs $registers registers; Android permits 255", registers <= 255)
        }
    }
    @Test fun `banner source wins over screenshot cache and manual selection wins over both`() {
        val row = com.nendo.argosy.data.local.entity.GameArtEntity(
            gameId = 1, slot = "BACKGROUND", sourceUrl = "https://example.test/hero.png",
            cachedPath = "/screenshots/first.jpg")
        fun resolved(value: com.nendo.argosy.data.local.entity.GameArtEntity) =
            listOf(value).toResolvedArt().backgroundPath
        assertEquals(row.sourceUrl, resolved(row))
        assertEquals("/manual/hero.png", resolved(row.copy(overridePath = "/manual/hero.png")))
        assertEquals(row.cachedPath, resolved(row.copy(cachedFromUrl = row.sourceUrl)))
        assertEquals("/backgrounds/legacy.jpg", resolved(row.copy(cachedPath = "/backgrounds/legacy.jpg")))
        assertEquals("ps3", platformAssetSlug("playstation-3"))
    }

    @Test fun `folder return restores identity after reordering and clamps a missing folder`() {
        val tiles = listOf(EclosiaTile(9, "PS3"), EclosiaTile(2, "Switch"), EclosiaTile(4, "PSP"))
        assertEquals(2, restoredPlatformFocus(4, tiles, 0))
        assertEquals(0, restoredPlatformFocus(4, tiles.reversed(), 2))
        assertEquals(2, restoredPlatformFocus(99, tiles, 20))
        assertEquals(0, restoredPlatformFocus(4, emptyList(), 2))
    }

}
