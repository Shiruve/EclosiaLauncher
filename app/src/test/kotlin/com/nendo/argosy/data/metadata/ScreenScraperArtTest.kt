package com.nendo.argosy.data.metadata

import com.nendo.argosy.data.model.ArtSlot
import com.nendo.argosy.data.preferences.MetadataProviderPreferences
import org.junit.Assert.*
import org.junit.Test

class ScreenScraperArtTest {
    private val reply = """{"response":{"jeux":[{"medias":[
        {"type":"ss","url":"https://media.example/screenshot.jpg"},
        {"type":"fanart","url":"https://media.example/hero.jpg"},
        {"type":"wheel-hd","url":"https://media.example/logo.png"},
        {"type":"box-2D","url":"https://media.example/cover.png"},
        {"type":"fanart","url":"file:///private.jpg"}
    ]}]}}"""

    @Test fun `background uses fanart while logo uses a wheel`() {
        assertEquals(listOf("https://media.example/hero.jpg"), ScreenScraperArt.decode(reply, ArtSlot.BACKGROUND).map { it.url })
        assertEquals(listOf("https://media.example/logo.png"), ScreenScraperArt.decode(reply, ArtSlot.LOGO).map { it.url })
        assertEquals(listOf("https://media.example/cover.png"), ScreenScraperArt.decode(reply, ArtSlot.COVER).map { it.url })
    }

    @Test fun `invalid and error replies do not become artwork`() {
        assertFalse(ScreenScraperArt.isReply("Erreur: bad credentials"))
        assertTrue(ScreenScraperArt.decode("{}", ArtSlot.BACKGROUND).isEmpty())
        assertTrue(ScreenScraperArt.decode(reply, ArtSlot.BOX_BACK).isEmpty())
    }

    @Test fun `account verification requires an identified user rather than search results`() {
        assertFalse(ScreenScraperArt.isAccountReply(reply))
        assertFalse(ScreenScraperArt.isAccountReply("""{"response":{"ssuser":{}}}"""))
        assertFalse(ScreenScraperArt.isAccountReply("Erreur: bad credentials"))
        assertTrue(ScreenScraperArt.isAccountReply("""{"response":{"ssuser":{"id":"qa-user","numid":"123"}}}"""))
    }

    @Test fun `provider preferences never print stored credentials`() {
        val prefs = MetadataProviderPreferences(screenScraper = mapOf("devpassword" to "private-dev-value", "sspassword" to "private-user-value"))
        assertFalse(prefs.toString().contains("private-dev-value"))
        assertFalse(prefs.toString().contains("private-user-value"))
    }
}
