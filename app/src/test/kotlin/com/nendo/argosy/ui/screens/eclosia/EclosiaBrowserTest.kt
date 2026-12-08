package com.nendo.argosy.ui.screens.eclosia

import org.junit.Assert.*
import org.junit.Test

class EclosiaBrowserTest {
    @Test fun `focus remains valid with empty library and across wrap boundaries`() {
        assertEquals(0, browserFocus(0, -4, 0))
        assertEquals(6, browserFocus(0, -1, 7))
        assertEquals(0, browserFocus(6, 1, 7))
        assertEquals(2, browserFocus(6, 3, 7))
    }
    @Test fun `platform aliases use the packaged folder artwork`() {
        assertEquals("n3ds", platformAssetSlug("3ds"))
        assertEquals("genesis", platformAssetSlug("megadrive"))
        assertEquals("psx", platformAssetSlug("ps1"))
        assertEquals("android", platformAssetSlug("androidapps"))
        assertNull(platformAssetSlug("unrecognized-platform"))
    }
}
