package com.nendo.argosy.data.update

import com.nendo.argosy.data.remote.github.VersionInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EclosiaVersionTest {
    @Test
    fun `prompt builds compare numerically across digit boundaries`() {
        assertTrue(UpdatePromptRules.isNewer("a0.0.1-02", "a0.0.1-01"))
        assertTrue(UpdatePromptRules.isNewer("a0.0.1-10", "a0.0.1-09"))
        assertTrue(UpdatePromptRules.isNewer("a0.0.1-100", "a0.0.1-99"))
        assertFalse(UpdatePromptRules.isNewer("a0.0.1-01", "a0.0.1-02"))
        assertFalse(UpdatePromptRules.isNewer("a0.0.1-01", "a0.0.1-01"))
    }

    @Test
    fun `base version takes precedence over prompt number`() {
        assertTrue(UpdatePromptRules.isNewer("a0.0.2-01", "a0.0.1-99"))
    }

    @Test
    fun `existing upstream version formats remain supported`() {
        assertNotNull(VersionInfo.parse("v3.3.0"))
        assertNotNull(VersionInfo.parse("3.3.0-beta.2"))
        assertNull(VersionInfo.parse("a0.0.1-invalid"))
    }
}
