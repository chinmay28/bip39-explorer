package io.github.chinmay28.bip39explorer.core

import java.net.URI
import java.util.Locale

/**
 * The address of a self-hosted bip39-explorer server, as typed on the first
 * screen — checked here, before the app hands it to the phone's browser.
 *
 * The app itself never opens it: it holds no network permission. A valid
 * address becomes an explicit ACTION_VIEW to the browser, which has its own.
 * That is also why the check is strict about shape: an address is one token
 * with no spaces, so a field meant for a host name can never quietly hold a
 * row of words.
 */
object ServerAddress {
    const val MAX_LENGTH = 512

    /** The server's own default port (server/cmd/bip39-explorer), for a bare host. */
    const val DEFAULT_PORT = 8788

    /**
     * A normalised `http(s)://host[:port][/path]`, or a failure whose message
     * the screen shows. A bare host (`192.168.1.20`, `pi.local`) gets `http://`
     * and the server's default port, as the server is reached on a LAN.
     */
    fun parse(raw: String): Result<String> {
        val text = raw.trim()
        if (text.isEmpty()) return fail("Type the server's address.")
        if (text.length > MAX_LENGTH) return fail("That is too long for an address.")
        if (text.any { it.isWhitespace() || it.isISOControl() }) return fail("An address has no spaces in it.")

        val hasScheme = Regex("^[A-Za-z][A-Za-z0-9+.-]*://").containsMatchIn(text)
        val uri = try {
            URI(if (hasScheme) text else "http://$text")
        } catch (_: Exception) {
            return fail("That is not an address.")
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return fail("Use an http:// or https:// address.")
        val host = uri.host?.lowercase(Locale.ROOT)
        if (host.isNullOrEmpty()) return fail("That address has no host.")
        if (uri.rawUserInfo != null) return fail("Leave the user name out of the address.")
        if (uri.rawFragment != null) return fail("Leave the #… part out of the address.")

        val port = when {
            uri.port != -1 -> uri.port
            !hasScheme -> DEFAULT_PORT
            else -> -1
        }
        val hostPart = if (host.contains(':') && !host.startsWith("[")) "[$host]" else host
        val path = uri.rawPath.orEmpty().ifEmpty { "/" }
        val query = uri.rawQuery?.let { "?$it" }.orEmpty()
        return Result.success("$scheme://$hostPart${if (port == -1) "" else ":$port"}$path$query")
    }

    private fun fail(message: String): Result<String> = Result.failure(IllegalArgumentException(message))
}
