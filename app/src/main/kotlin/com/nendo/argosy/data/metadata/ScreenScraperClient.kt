package com.nendo.argosy.data.metadata

import com.nendo.argosy.BuildConfig
import com.nendo.argosy.data.local.entity.GameEntity
import com.nendo.argosy.data.model.ArtProvider
import com.nendo.argosy.data.model.ArtSlot
import com.nendo.argosy.data.model.ServerArt
import com.nendo.argosy.data.preferences.MetadataProviderPreferencesRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

internal object ScreenScraperArt {
    private val adapter = Moshi.Builder().build().adapter(Any::class.java)

    fun decode(body: String, slot: ArtSlot): List<ServerArt> {
        val root = runCatching { adapter.fromJson(body) as? Map<*, *> }.getOrNull() ?: return emptyList()
        val response = root["response"] as? Map<*, *> ?: return emptyList()
        val types = when (slot) {
            ArtSlot.COVER -> setOf("box-2d", "box-2d-front")
            ArtSlot.BACKGROUND -> setOf("fanart")
            ArtSlot.LOGO -> setOf("wheel", "wheel-hd", "wheel-steel")
            ArtSlot.BOX_3D -> setOf("box-3d")
            ArtSlot.BOX_BACK -> setOf("box-2d-back")
            ArtSlot.BOX_SPINE -> setOf("box-2d-side")
        }
        val found = mutableListOf<ServerArt>()
        fun add(type: String?, value: String?) {
            if (type?.lowercase() in types && value?.startsWith("https://") == true) {
                found.add(ServerArt(value, ArtProvider.SCREENSCRAPER))
            }
        }
        fun visit(node: Any?) {
            when (node) {
                is Map<*, *> -> {
                    add(node["type"] as? String, node["url"] as? String)
                    node.forEach { (key, value) ->
                        if (key is String && key.startsWith("media_")) add(key.removePrefix("media_"), value as? String)
                        visit(value)
                    }
                }
                is List<*> -> node.forEach { visit(it) }
            }
        }
        visit(response["jeu"] ?: (response["jeux"] as? List<*>)?.take(5))
        return found.distinctBy { it.url }.take(48)
    }

    fun isAccountReply(body: String): Boolean = runCatching {
        val response = (adapter.fromJson(body) as? Map<*, *>)?.get("response") as? Map<*, *>
        val user = response?.get("ssuser") as? Map<*, *>
        user?.get("id")?.toString().isNullOrBlank().not()
    }.getOrDefault(false)

    fun isReply(body: String): Boolean = runCatching {
        (adapter.fromJson(body) as? Map<*, *>)?.get("response") is Map<*, *>
    }.getOrDefault(false)
}

@Singleton
class ScreenScraperClient @Inject constructor(private val preferences: MetadataProviderPreferencesRepository) {
    private val mutex = Mutex()
    private var account: Map<String, String>? = null
    private val replies = linkedMapOf<String, String>()

    suspend fun isConfigured(): Boolean = credentials() != null

    suspend fun artFor(game: GameEntity, slot: ArtSlot): List<ServerArt> = mutex.withLock {
        val credentials = credentials() ?: return@withLock emptyList()
        val signature = credentials
        if (signature != account) {
            replies.clear()
            account = signature
        }
        val key = game.ssId?.let { "id:$it" } ?: "title:${game.title}"
        val body = replies[key] ?: run {
            val endpoint = if (game.ssId != null) "jeuInfos.php" else "jeuRecherche.php"
            val parameter = if (game.ssId != null) "gameid" else "recherche"
            val result = fetch(credentials, endpoint, parameter, game.ssId?.toString() ?: game.title)
            if (result !is ProviderResult.Found) return@withLock emptyList()
            if (replies.size >= 8) replies.remove(replies.keys.first())
            replies[key] = result.value
            result.value
        }
        withContext(Dispatchers.IO) { ScreenScraperArt.decode(body, slot) }
    }

    suspend fun verify(): ProviderResult<Unit> = mutex.withLock {
        val credentials = credentials() ?: return@withLock ProviderResult.Unauthorized
        when (val result = fetch(credentials, "ssuserInfos.php")) {
            is ProviderResult.Found -> if (withContext(Dispatchers.IO) { ScreenScraperArt.isAccountReply(result.value) }) {
                ProviderResult.Found(Unit)
            } else {
                ProviderResult.Unauthorized
            }
            ProviderResult.Unauthorized -> ProviderResult.Unauthorized
            else -> ProviderResult.NetworkError
        }
    }

    private suspend fun credentials(): Map<String, String>? {
        val values = preferences.preferences.first().screenScraper
        return values.takeIf { it.keys.containsAll(MetadataProviderPreferencesRepository.SCREEN_SCRAPER_FIELDS) }
    }

    private suspend fun fetch(values: Map<String, String>, endpoint: String, parameter: String? = null, value: String? = null): ProviderResult<String> {
        val url = "https://api.screenscraper.fr/api2/$endpoint".toHttpUrl().newBuilder()
            .addQueryParameter("softname", "Eclosia ${BuildConfig.VERSION_NAME}")
            .addQueryParameter("output", "json")
            .apply { if (parameter != null) addQueryParameter(parameter, value) }
            .apply { values.forEach { (key, text) -> addQueryParameter(key, text) } }.build()
        val reply = MetadataHttp.execute(Request.Builder().url(url).build()) ?: return ProviderResult.NetworkError
        val valid = withContext(Dispatchers.IO) { ScreenScraperArt.isReply(reply.body) }
        return when {
            reply.code == 401 || reply.code == 403 -> ProviderResult.Unauthorized
            reply.code == 400 -> ProviderResult.Unauthorized
            reply.code !in 200..299 -> ProviderResult.NetworkError
            valid -> ProviderResult.Found(reply.body)
            else -> ProviderResult.NotFound
        }
    }
}
