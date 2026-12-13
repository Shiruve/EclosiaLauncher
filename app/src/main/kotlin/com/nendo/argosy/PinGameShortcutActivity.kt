package com.nendo.argosy

import androidx.activity.ComponentActivity
import android.app.AlertDialog
import android.content.pm.LauncherApps
import android.os.Bundle
import com.nendo.argosy.data.repository.PinnedGamesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Receives requestPinShortcut when Eclosia is the default HOME app.
 */
@AndroidEntryPoint
class PinGameShortcutActivity : ComponentActivity() {
    @Inject lateinit var shortcuts: PinnedGamesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcher = getSystemService(LauncherApps::class.java)
        val request = launcher.getPinItemRequest(intent)
        val info = request?.shortcutInfo
        if (request == null || !request.isValid || info == null ||
            request.requestType != LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT) {
            finish()
            return
        }
        AlertDialog.Builder(this)
            .setTitle(R.string.eclosia_shortcut_add)
            .setMessage(info.shortLabel)
            .setPositiveButton(R.string.eclosia_shortcut_add) { _, _ ->
                if (request.isValid && request.accept()) shortcuts.remember(info)
                finish()
            }
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .show()
    }
}
