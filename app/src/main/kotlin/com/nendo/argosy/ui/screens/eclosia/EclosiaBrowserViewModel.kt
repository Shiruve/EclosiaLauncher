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

internal enum class BrowserSection { PLATFORMS, ALL, FAVORITES, APPS }
internal data class BrowserLocation(val section: BrowserSection = BrowserSection.PLATFORMS, val platformId: Long? = null)
data class EclosiaTile(
    val id: Long, val title: String, val icon: String? = null,
    val hero: String? = null, val logo: String? = null,
    val game: Boolean = false, val installed: Boolean = false, val count: Int = 0, val remote: Boolean = false, val packageName: String? = null, val iconPackageName: String? = null
)
data class EclosiaBrowserState(
    val tiles: List<EclosiaTile> = emptyList(), val platformTitle: String? = null,
    val rows: Int = com.nendo.argosy.ui.theme.generated.ComponentDefaults.Eclosia.gridRowsDefault,
    val section: Int = 0, val loading: Boolean = true, val error: Boolean = false,
    val platformId: Long? = null
)

internal fun browserHorizontalFocus(current: Int, delta: Int, count: Int, rows: Int): Int {
    if (count == 0) return 0
    val columns = (count + rows - 1) / rows
    val column = (current / rows + delta).mod(columns)
    return (column * rows + current.mod(rows)).coerceAtMost(count - 1)
}

internal fun browserSection(current: Int, delta: Int): Int = (current + delta).mod(EclosiaBrowserViewModel.DOCK_COUNT)

internal fun browserFocus(current: Int, delta: Int, count: Int): Int =
    if (count == 0) 0 else (current + delta).mod(count)

internal fun restoredPlatformFocus(platformId: Long, tiles: List<EclosiaTile>, fallback: Int): Int =
    tiles.indexOfFirst { it.id == platformId }.takeIf { it >= 0 }
        ?: fallback.coerceIn(0, (tiles.size - 1).coerceAtLeast(0))

@HiltViewModel
class EclosiaBrowserViewModel @Inject constructor(
    platforms: PlatformRepository,
    games: GameRepository,
    images: ImageCacheManager,
    preferences: UserPreferencesRepository,
    private val androidScanner: com.nendo.argosy.data.scanner.AndroidGameScanner,
    private val peanuts: com.nendo.argosy.data.emulator.PeanutsBuilds,
    private val apps: com.nendo.argosy.data.repository.AppsRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val displayAffinity: com.nendo.argosy.util.DisplayAffinityHelper,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
    sync: com.nendo.argosy.ui.screens.home.delegates.HomeSyncDelegate
) : ViewModel() {
    private var initialized = false
    fun initialize(section: Int, platformId: Long?) {
        if (initialized) return
        initialized = true
        location.value = BrowserLocation(if (platformId == null) BrowserSection.entries[section] else BrowserSection.PLATFORMS, platformId)
    }

    private val location = MutableStateFlow(BrowserLocation())
    private var parentFocus = 0
    private var returningPlatformId: Long? = null
    private val _focus = MutableStateFlow(0)
    val focus = _focus.asStateFlow()
    private val _dock = MutableStateFlow<Int?>(null)
    val dock = _dock.asStateFlow()
    private val installedApps = apps.packageChanges.map {
        androidScanner.scanInstalledGames(enrichMetadata = false)
        apps.getInstalledApps(includeSystemApps = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val visibleApps = combine(installedApps, preferencesRepository.preferences, preferencesRepository.eclosiaGridRows) { installed, prefs, rows ->
        com.nendo.argosy.data.repository.AppListFilter.ordered(installed.filter {
            com.nendo.argosy.data.repository.AppListFilter.isShown(it, prefs.hiddenApps, prefs.visibleSystemApps, false)
        }, prefs.appOrder) to rows
    }
    private val _launches = MutableSharedFlow<Pair<android.content.Intent, android.os.Bundle?>>()
    val launches = _launches.asSharedFlow()
    fun launchApp(packageName: String) {
        val intent = apps.getLaunchIntent(packageName) ?: return
        viewModelScope.launch {
            val prefs = preferencesRepository.preferences.first()
            val options = displayAffinity.getAppLaunchOptions(
                preferredScreenKey = prefs.appDisplayTargets[packageName],
                rolesSwapped = com.nendo.argosy.data.preferences.SessionStateStore(context).isRolesSwapped(),
                occupiedDisplayId = com.nendo.argosy.DualScreenManagerHolder.instance?.emulatorDisplayId,
                defaultTarget = prefs.appsDisplayTarget
            )
            _launches.emit(intent to options)
        }
    }
    val state = combine(platforms.observeVisiblePlatforms(), games.observeAllList(), images.gameArt, location, visibleApps) { ps, gs, art, loc, appsConfig ->
        val installed = appsConfig.first
        val visibleIds = ps.map { it.id }.toSet()
        val visible = gs.filter { !it.isHidden && it.platformId in visibleIds }
        val counts = visible.groupingBy { it.platformId }.eachCount()
        val platform = ps.firstOrNull { it.id == loc.platformId }
        val tiles = if (loc.section == BrowserSection.APPS) {
            installed.mapIndexed { index, app ->
                EclosiaTile(index.toLong(), app.label, installed = true, packageName = app.packageName, iconPackageName = app.packageName)
            }
        } else if (loc.section == BrowserSection.PLATFORMS && loc.platformId == null) {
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
                        a?.logoPath, game = true, installed = g.isDownloaded || g.playableInPeanuts || g.packageName != null, remote = g.rommId != null, iconPackageName = g.packageName)
                }
        }
        EclosiaBrowserState(tiles, platform?.name, rows = appsConfig.second, section = loc.section.ordinal, loading = false, platformId = loc.platformId)
    }.flowOn(Dispatchers.Default)
        .catch { emit(EclosiaBrowserState(loading = false, error = true)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EclosiaBrowserState())

    init {
        sync.initializeRomM(viewModelScope, onSyncComplete = {}, onFavoritesRefreshed = {})
        viewModelScope.launch { preferences.applyEclosiaAppearance(ColorTokens.Domain.Eclosia.purple.toArgb()) }
        viewModelScope.launch {
            state.collect { browser ->
                val returning = returningPlatformId
                if (returning != null) {
                    if (browser.platformId == null && browser.section == BrowserSection.PLATFORMS.ordinal && !browser.loading && !browser.error) {
                        _focus.value = restoredPlatformFocus(returning, browser.tiles, parentFocus)
                        if (browser.tiles.any { it.id == returning }) returningPlatformId = null
                    }
                } else {
                    _focus.value = _focus.value.coerceIn(0, (browser.tiles.size - 1).coerceAtLeast(0))
                }
            }
        }
    }
    fun refreshNativeBuilds() { viewModelScope.launch { peanuts.refresh() } }
    fun select(index: Int) { returningPlatformId = null; _dock.value = null; _focus.value = index }
    fun move(delta: Int) { returningPlatformId = null; _dock.value = null; _focus.value = browserFocus(_focus.value, delta, state.value.tiles.size) }
    fun moveColumn(delta: Int, rows: Int) {
        returningPlatformId = null
        _dock.value = null
        _focus.value = browserHorizontalFocus(_focus.value, delta, state.value.tiles.size, rows)
    }
    fun focusDock(delta: Int = 0) { returningPlatformId = null; _dock.value = ((_dock.value ?: 0) + delta).mod(DOCK_COUNT) }
    fun leaveDock() { _dock.value = null }
    fun openPlatform(id: Long) {
        returningPlatformId = null
        parentFocus = state.value.tiles.indexOfFirst { it.id == id }.coerceAtLeast(0)
        location.value = BrowserLocation(platformId = id)
        _focus.value = 0
        _dock.value = null
    }
    fun cycleSection(delta: Int) {
        val next = browserSection(_dock.value ?: location.value.section.ordinal, delta)
        if (next < BrowserSection.entries.size) showSection(next)
        _dock.value = next
    }
    fun showSection(section: Int) { returningPlatformId = null; location.value = BrowserLocation(BrowserSection.entries[section]); _focus.value = 0; _dock.value = null }
    fun back(): Boolean {
        val platformId = location.value.platformId
        if (platformId != null) {
            returningPlatformId = platformId
            location.value = BrowserLocation()
            _dock.value = null
            return true
        }
        if (location.value == BrowserLocation()) return false
        showSection(0)
        return true
    }
    companion object { const val DOCK_COUNT = 7 }
}

private val platformAssets = setOf("switch", "n3ds", "nds", "gc", "wii", "wiiu", "gba", "gb", "gbc", "nes", "snes", "n64", "psx", "ps2", "ps3", "psp", "psvita", "dreamcast", "saturn", "genesis", "mastersystem", "gamegear", "android", "steam", "windows", "rpgmaker")
internal fun platformAssetSlug(slug: String): String? {
    val mapped = when (slug) {
        "3ds", "new_nintendo3ds", "new-nintendo-3ds" -> "n3ds"; "gamecube", "ngc", "nintendo-gamecube" -> "gc"; "sfc" -> "snes"; "famicom" -> "nes"
        "nintendoswitch", "nswitch", "nintendo-switch" -> "switch"
        "dsi", "ndsi", "nintendo-dsi", "nintendo_dsi" -> "nds"
        "vita" -> "psvita"
        "megadrive" -> "genesis"; "ps1", "playstation" -> "psx"
        "playstation3", "playstation-3", "sony-playstation-3" -> "ps3"
        "androidgames", "androidapps", "android_app" -> "android"
        else -> slug
    }
    return mapped.takeIf { it in platformAssets }
}
private fun asset(slug: String, kind: String) = "file:///android_asset/eclosia/platforms/$slug/$kind.png"
