package com.nendo.argosy.ui.screens.eclosia

import androidx.compose.ui.graphics.toArgb
import com.nendo.argosy.data.preferences.UserPreferencesRepository
import com.nendo.argosy.ui.theme.generated.ColorTokens
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nendo.argosy.data.cache.ImageCacheManager
import com.nendo.argosy.data.repository.GameRepository
import com.nendo.argosy.data.repository.PlatformRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

internal enum class BrowserSection { PLATFORMS, ALL, FAVORITES }
internal data class BrowserLocation(val section: BrowserSection = BrowserSection.PLATFORMS, val platformId: Long? = null)
data class EclosiaTile(
    val id: Long, val title: String, val icon: String? = null,
    val hero: String? = null, val logo: String? = null,
    val game: Boolean = false, val installed: Boolean = false, val count: Int = 0, val remote: Boolean = false
)
data class EclosiaBrowserState(
    val tiles: List<EclosiaTile> = emptyList(), val platformTitle: String? = null,
    val section: Int = 0, val loading: Boolean = true, val error: Boolean = false
)

internal fun browserFocus(current: Int, delta: Int, count: Int): Int =
    if (count == 0) 0 else (current + delta).mod(count)

@HiltViewModel
class EclosiaBrowserViewModel @Inject constructor(
    platforms: PlatformRepository,
    games: GameRepository,
    images: ImageCacheManager,
    preferences: UserPreferencesRepository,
    sync: com.nendo.argosy.ui.screens.home.delegates.HomeSyncDelegate
) : ViewModel() {
    private var initialized = false
    fun initialize(section: Int, platformId: Long?) {
        if (initialized) return
        initialized = true
        location.value = BrowserLocation(if (platformId == null) BrowserSection.entries[section] else BrowserSection.PLATFORMS, platformId)
    }

    private val location = MutableStateFlow(BrowserLocation())
    private val _focus = MutableStateFlow(0)
    val focus = _focus.asStateFlow()
    private val _dock = MutableStateFlow<Int?>(null)
    val dock = _dock.asStateFlow()
    val state = combine(platforms.observeVisiblePlatforms(), games.observeAllList(), images.gameArt, location) { ps, gs, art, loc ->
        val visibleIds = ps.map { it.id }.toSet()
        val visible = gs.filter { !it.isHidden && it.platformId in visibleIds }
        val counts = visible.groupingBy { it.platformId }.eachCount()
        val platform = ps.firstOrNull { it.id == loc.platformId }
        val tiles = if (loc.section == BrowserSection.PLATFORMS && loc.platformId == null) {
            ps.filter { (counts[it.id] ?: 0) > 0 }.sortedWith(compareBy({ it.sortOrder }, { it.name })).map { p ->
                val slug = platformAssetSlug(p.slug)
                EclosiaTile(p.id, p.name, slug?.let { asset(it, "icon") },
                    slug?.takeUnless { it == "android" }?.let { asset(it, "hero") }, slug?.takeUnless { it == "android" }?.let { asset(it, "logo") },
                    count = counts[p.id] ?: 0)
            }
        } else {
            visible.filter { (loc.platformId == null || it.platformId == loc.platformId) &&
                (loc.section != BrowserSection.FAVORITES || it.isFavorite) }
                .sortedBy { it.sortTitle.lowercase() }.map { g ->
                    val a = art[g.id]
                    EclosiaTile(g.id, g.title, a?.coverPath, a?.backgroundPath ?: a?.coverPath,
                        a?.logoPath, game = true, installed = g.isDownloaded, remote = g.rommId != null)
                }
        }
        EclosiaBrowserState(tiles, platform?.name, loc.section.ordinal, loading = false)
    }.flowOn(Dispatchers.Default)
        .catch { emit(EclosiaBrowserState(loading = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EclosiaBrowserState())

    init {
        sync.initializeRomM(viewModelScope, onSyncComplete = {}, onFavoritesRefreshed = {})
        viewModelScope.launch { preferences.applyEclosiaAppearance(ColorTokens.Domain.Eclosia.purple.toArgb()) }
        viewModelScope.launch {
            state.collect { _focus.value = _focus.value.coerceIn(0, (it.tiles.size - 1).coerceAtLeast(0)) }
        }
    }
    fun select(index: Int) { _dock.value = null; _focus.value = index }
    fun move(delta: Int) { _dock.value = null; _focus.value = browserFocus(_focus.value, delta, state.value.tiles.size) }
    fun focusDock(delta: Int = 0) { _dock.value = ((_dock.value ?: 0) + delta).mod(DOCK_COUNT) }
    fun leaveDock() { _dock.value = null }
    fun openPlatform(id: Long) { location.value = BrowserLocation(platformId = id); _focus.value = 0 }
    fun showSection(section: Int) { location.value = BrowserLocation(BrowserSection.entries[section]); _focus.value = 0; _dock.value = null }
    fun back(): Boolean {
        if (location.value == BrowserLocation()) return false
        showSection(0)
        return true
    }
    companion object { const val DOCK_COUNT = 6 }
}

private val platformAssets = setOf("switch", "n3ds", "nds", "gc", "wii", "wiiu", "gba", "gb", "gbc", "nes", "snes", "n64", "psx", "ps2", "psp", "psvita", "dreamcast", "saturn", "genesis", "mastersystem", "gamegear", "android", "steam", "windows", "rpgmaker")
internal fun platformAssetSlug(slug: String): String? {
    val mapped = when (slug) {
        "3ds", "new_nintendo3ds", "new-nintendo-3ds" -> "n3ds"; "gamecube", "ngc", "nintendo-gamecube" -> "gc"; "sfc" -> "snes"; "famicom" -> "nes"
        "nintendoswitch", "nswitch", "nintendo-switch" -> "switch"
        "dsi", "ndsi", "nintendo-dsi", "nintendo_dsi" -> "nds"
        "vita" -> "psvita"
        "megadrive" -> "genesis"; "ps1", "playstation" -> "psx"
        "androidgames", "androidapps", "android_app" -> "android"
        else -> slug
    }
    return mapped.takeIf { it in platformAssets }
}
private fun asset(slug: String, kind: String) = "file:///android_asset/eclosia/platforms/$slug/$kind.png"
