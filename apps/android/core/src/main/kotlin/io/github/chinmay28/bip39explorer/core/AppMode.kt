package io.github.chinmay28.bip39explorer.core

/**
 * Which explorer the app is: the self-hosted one on a server (opened in the
 * phone's browser, because this app has no network of its own) or the native
 * one that runs on this phone.
 */
enum class AppMode { SERVER, PHONE }

/**
 * What the app remembers: the mode, and the server's address. Each mode
 * keeps its own — switching to the phone never forgets the address, and the
 * phone explorer has nothing to lose (it keeps no data at all).
 */
data class ModeState(val mode: AppMode? = null, val serverAddress: String? = null) {
    /** The address, only if it is still a valid one. */
    val server: String? get() = serverAddress?.let { ServerAddress.parse(it).getOrNull() }
}

/** What a launch, or a tap on a switch, should do. */
sealed interface ModeAction {
    /** The first screen, to choose (or, with [askAddress], to type the address). */
    data class Choose(val preselect: AppMode?, val askAddress: Boolean) : ModeAction

    /** The native explorer. */
    data object Phone : ModeAction

    /** Hand [url] to the browser. */
    data class Browser(val url: String) : ModeAction
}

/**
 * Every mode decision, in one place, with no Android in it.
 *
 * - A first launch shows the choice.
 * - In phone mode a launch opens the explorer.
 * - In server mode a launch shows the first screen with the server already
 *   chosen and its address filled in: the explorer is in the browser, and the
 *   app is the place you start it from — and switch back from, one tap away.
 * - "Open my server" from the explorer opens the remembered address in the
 *   browser at once, and only asks for one when none is known; the state
 *   changes only once an address is accepted, so Back from that question
 *   leaves the phone mode exactly as it was.
 */
object ModeSwitch {
    fun onLaunch(state: ModeState): ModeAction = when (state.mode) {
        null -> ModeAction.Choose(preselect = null, askAddress = false)
        AppMode.PHONE -> ModeAction.Phone
        AppMode.SERVER -> ModeAction.Choose(preselect = AppMode.SERVER, askAddress = state.server == null)
    }

    fun toServer(state: ModeState): ModeAction =
        state.server?.let { ModeAction.Browser(it) } ?: ModeAction.Choose(preselect = AppMode.SERVER, askAddress = true)

    /** The state after the person opens their server; [address] already checked. */
    fun openedServer(state: ModeState, address: String): ModeState = state.copy(mode = AppMode.SERVER, serverAddress = address)

    /** The state after choosing the phone; the server's address stays remembered. */
    fun toPhone(state: ModeState): ModeState = state.copy(mode = AppMode.PHONE)

    /** The line that says which mode this is, always on screen. */
    fun describe(state: ModeState): String = when (state.mode) {
        AppMode.PHONE, null -> "on this phone"
        AppMode.SERVER -> state.server?.let { "server · ${hostOf(it)}" } ?: "server"
    }

    fun hostOf(url: String): String = url.substringAfter("://").substringBefore('/')
}
