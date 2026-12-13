package com.nendo.argosy.data.repository

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.os.Process
import androidx.core.graphics.drawable.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class PinnedGame(val key: String, val packageName: String, val shortcutId: String,
    val title: String, val icon: String?)

/** Store shortcut identities, never a reconstructed JoiPlay or Peanuts command. Android keeps
 * the original launch payload and grants access only to the current default launcher. */
@Singleton
class PinnedGamesRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val launcher = context.getSystemService(LauncherApps::class.java)
    private val prefs = context.getSharedPreferences("eclosia_pinned_games", Context.MODE_PRIVATE)
    private val _games = MutableStateFlow(read())
    val games = _games.asStateFlow()

    @Synchronized
    fun remember(info: ShortcutInfo) {
        if (info.userHandle != Process.myUserHandle()) return
        val key = shortcutKey(info.`package`, info.id)
        val icon = runCatching {
            val drawable = launcher.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
                ?: return@runCatching null
            val image = drawable.toBitmap(192, 192, Bitmap.Config.ARGB_8888)
            val file = File(context.filesDir, "shortcut-icons/$key.png")
            file.parentFile?.mkdirs()
            file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        }.getOrNull()
        val entry = PinnedGame(key, info.`package`, info.id,
            info.longLabel?.toString() ?: info.shortLabel?.toString() ?: info.`package`, icon)
        write(_games.value.filterNot { it.key == key } + entry)
    }

    @Synchronized
    fun refresh() {
        if (!launcher.hasShortcutHostPermission()) return
        runCatching {
            val current = launcher.getShortcuts(LauncherApps.ShortcutQuery()
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED), Process.myUserHandle())
                .orEmpty().filter { it.isEnabled }
            current.forEach(::remember)
            val keys = current.map { shortcutKey(it.`package`, it.id) }.toSet()
            write(_games.value.filter { it.key in keys })
        }
    }

    fun launch(key: String) {
        val game = _games.value.firstOrNull { it.key == key } ?: return
        launcher.startShortcut(game.packageName, game.shortcutId, null, null, Process.myUserHandle())
    }

    @Synchronized
    fun remove(key: String) {
        val game = _games.value.firstOrNull { it.key == key } ?: return
        val remaining = _games.value.filterNot { it.key == key }
        launcher.pinShortcuts(game.packageName, remaining.filter { it.packageName == game.packageName }
            .map { it.shortcutId }, Process.myUserHandle())
        write(remaining)
        game.icon?.let { File(it).delete() }
    }

    private fun read(): List<PinnedGame> = runCatching {
        val data = JSONArray(prefs.getString("games", "[]"))
        (0 until data.length()).map { index -> data.getJSONObject(index).let {
            PinnedGame(it.getString("key"), it.getString("package"), it.getString("id"),
                it.getString("title"), it.optString("icon").takeIf(String::isNotBlank))
        } }
    }.getOrDefault(emptyList())

    private fun write(games: List<PinnedGame>) {
        val data = JSONArray()
        games.forEach { data.put(JSONObject().put("key", it.key).put("package", it.packageName)
            .put("id", it.shortcutId).put("title", it.title).put("icon", it.icon.orEmpty())) }
        prefs.edit().putString("games", data.toString()).apply()
        _games.value = games
    }
}

internal fun shortcutKey(packageName: String, shortcutId: String): String =
    MessageDigest.getInstance("SHA-256").digest("$packageName\u0000$shortcutId".toByteArray())
        .joinToString("") { "%02x".format(it) }

internal fun peanutsShortcutTitleId(packageName: String, shortcutId: String): String? =
    shortcutId.removePrefix("game-").takeIf {
        packageName == com.nendo.argosy.data.emulator.PeanutsNative.PACKAGE &&
            shortcutId.startsWith("game-") && it.matches(Regex("01[0-9A-Fa-f]{14}"))
    }?.uppercase()
