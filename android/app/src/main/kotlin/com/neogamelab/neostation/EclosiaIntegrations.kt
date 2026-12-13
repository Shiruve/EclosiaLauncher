package com.neogamelab.neostation

import android.app.Activity
import android.app.ActivityOptions
import android.app.AlertDialog
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.view.Display
import io.flutter.plugin.common.BinaryMessenger
import io.flutter.plugin.common.MethodChannel
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

internal object EclosiaShortcuts {
    private fun prefs(context: Context) = context.getSharedPreferences("eclosia_shortcuts", Context.MODE_PRIVATE)

    @Synchronized
    fun list(context: Context): List<Map<String, String>> {
        val launcher = context.getSystemService(LauncherApps::class.java)
        if (launcher.hasShortcutHostPermission()) {
            val active = launcher.getShortcuts(LauncherApps.ShortcutQuery()
                .setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED), Process.myUserHandle()).orEmpty()
                .filter { it.isEnabled }
            val rows = JSONArray()
            for (info in active) {
                val key = MessageDigest.getInstance("SHA-256").digest("${info.`package`}\u0000${info.id}".toByteArray())
                    .joinToString("") { "%02x".format(it) }
                val file = File(context.filesDir, "eclosia-shortcuts/$key.png")
                runCatching {
                    val icon = launcher.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
                    if (icon != null) {
                        file.parentFile?.mkdirs()
                        val image = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
                        icon.setBounds(0, 0, image.width, image.height)
                        icon.draw(Canvas(image))
                        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        image.recycle()
                    }
                }
                rows.put(JSONObject().put("key", key).put("package", info.`package`).put("id", info.id)
                    .put("title", (info.longLabel ?: info.shortLabel ?: info.id).toString())
                    .put("icon", if (file.isFile) file.absolutePath else ""))
            }
            prefs(context).edit().putString("rows", rows.toString()).apply()
        }
        val rows = JSONArray(prefs(context).getString("rows", "[]"))
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            listOf("key", "package", "id", "title", "icon").associateWith { row.optString(it) }
        }
    }

    fun launch(context: Context, key: String) {
        val row = list(context).firstOrNull { it["key"] == key } ?: error("Shortcut unavailable")
        val options = ActivityOptions.makeBasic().apply { launchDisplayId = Display.DEFAULT_DISPLAY }.toBundle()
        context.getSystemService(LauncherApps::class.java).startShortcut(row.getValue("package"),
            row.getValue("id"), null, options, Process.myUserHandle())
    }

    fun remove(context: Context, key: String) {
        val rows = list(context)
        val row = rows.firstOrNull { it["key"] == key } ?: return
        context.getSystemService(LauncherApps::class.java).pinShortcuts(row.getValue("package"),
            rows.filter { it["package"] == row["package"] && it["key"] != key }.map { it.getValue("id") },
            Process.myUserHandle())
        list(context)
    }
}

class EclosiaPinActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = getSystemService(LauncherApps::class.java).getPinItemRequest(intent)
        if (request == null || !request.isValid || request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
            finish()
            return
        }
        val info: ShortcutInfo = request.shortcutInfo ?: run { finish(); return }
        AlertDialog.Builder(this).setTitle(R.string.eclosia_pin_game).setMessage(info.shortLabel)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                if (request.isValid) request.accept()
                finish()
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setOnCancelListener { finish() }.show()
    }
}

class EclosiaIntegrations(private val activity: Activity) {
    fun attach(messenger: BinaryMessenger) {
        val queue = MethodChannel(messenger, "fr.eclosia.launcher/integrations",
            io.flutter.plugin.common.StandardMethodCodec.INSTANCE,
            messenger.makeBackgroundTaskQueue())
        queue.setMethodCallHandler { call, result ->
            try {
                when (call.method) {
                    "shortcuts" -> result.success(EclosiaShortcuts.list(activity))
                    "launchShortcut" -> {
                        EclosiaShortcuts.launch(activity, requireNotNull(call.argument<String>("key")))
                        result.success(null)
                    }
                    "removeShortcut" -> {
                        EclosiaShortcuts.remove(activity, requireNotNull(call.argument<String>("key")))
                        result.success(null)
                    }
                    "buildExists" -> result.success(buildExists(requireNotNull(call.argument<String>("path"))))
                    "deleteBuild" -> { deleteBuild(requireNotNull(call.argument<String>("path"))); result.success(null) }
                    else -> result.notImplemented()
                }
            } catch (e: Exception) { result.error("eclosia_integration", e.message, null) }
        }
    }

    private fun buildExists(path: String): Boolean {
        val uri = Uri.parse(path)
        if (uri.scheme != "content") return File(if (uri.scheme == "file") uri.path.orEmpty() else path).isFile
        return activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { it.moveToFirst() } == true
    }

    private fun deleteBuild(path: String) {
        val uri = Uri.parse(path)
        if (uri.scheme == "content") {
            require(DocumentsContract.isDocumentUri(activity, uri))
            val name = activity.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: error("Build unavailable")
            require(name.substringAfterLast('.').lowercase() in setOf("nup", "nutshell"))
            check(DocumentsContract.deleteDocument(activity.contentResolver, uri)) { "Build deletion failed" }
        } else {
            val file = File(if (uri.scheme == "file") uri.path.orEmpty() else path)
            require(file.isFile && file.extension.lowercase() in setOf("nup", "nutshell"))
            check(file.delete()) { "Build deletion failed" }
        }
    }
}
