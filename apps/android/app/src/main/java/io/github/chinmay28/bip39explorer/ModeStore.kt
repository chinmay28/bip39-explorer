package io.github.chinmay28.bip39explorer

import android.content.Context
import io.github.chinmay28.bip39explorer.core.AppMode
import io.github.chinmay28.bip39explorer.core.ModeState

/**
 * Where [ModeState] is kept: two private preferences, the mode and the
 * server's address. That is all the app remembers — the phone explorer has no
 * data of its own to keep — and allowBackup stays off, so not even that
 * leaves the phone.
 */
class ModeStore(context: Context) {
    private val prefs = context.getSharedPreferences("mode", Context.MODE_PRIVATE)

    fun load(): ModeState = ModeState(
        mode = prefs.getString(KEY_MODE, null)?.let { runCatching { AppMode.valueOf(it) }.getOrNull() },
        serverAddress = prefs.getString(KEY_SERVER, null),
    )

    fun save(state: ModeState) {
        prefs.edit()
            .putString(KEY_MODE, state.mode?.name)
            .putString(KEY_SERVER, state.serverAddress)
            .apply()
    }

    private companion object {
        const val KEY_MODE = "mode"
        const val KEY_SERVER = "server_address"
    }
}
