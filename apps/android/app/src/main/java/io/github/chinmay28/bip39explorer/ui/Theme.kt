package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.chinmay28.bip39explorer.core.Family
import io.github.chinmay28.bip39explorer.core.WebTokens

/**
 * The web client's tokens as Compose colours, light and dark from the
 * system — the same values as apps/web/src/styles.css (WebTokensTest pins
 * them). The seven family hues are information: the colour says what kind of
 * knowledge an edge is, so they are used for that and for nothing else.
 */
@Immutable
class Palette(private val tokens: Map<String, String>) {
    private fun c(name: String) = Color(WebTokens.argb(tokens.getValue(name)))

    val bg = c("bg")
    val surface = c("surface")
    val sunk = c("sunk")
    val text = c("text")
    val muted = c("muted")
    val border = c("border")
    val primary = c("primary")
    val primaryInk = c("primary-ink")

    private val fam = Family.entries.associateWith { c("fam-${it.token}") }
    private val famBg = Family.entries.associateWith { c("fam-${it.token}-bg") }

    fun family(f: Family): Color = fam.getValue(f)
    fun familyBg(f: Family): Color = famBg.getValue(f)

    companion object {
        val LIGHT = Palette(WebTokens.LIGHT)
        val DARK = Palette(WebTokens.DARK)

        /** The badge artwork is dark in both themes, as on the web. */
        val BADGE_PLATE = Color(0xFF101010)
    }
}

val LocalPalette = staticCompositionLocalOf { Palette.LIGHT }

/** Monospace for every word and number, as `--mono` on the web. */
val Mono = FontFamily.Monospace

/** The web's `--radius`. */
val Radius = 12.dp

@Composable
fun Bip39Theme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) Palette.DARK else Palette.LIGHT
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.primary,
        onPrimary = p.primaryInk,
        secondary = p.primary,
        onSecondary = p.primaryInk,
        background = p.bg,
        onBackground = p.text,
        surface = p.surface,
        onSurface = p.text,
        surfaceVariant = p.sunk,
        onSurfaceVariant = p.muted,
        surfaceContainer = p.surface,
        outline = p.border,
        outlineVariant = p.border,
        secondaryContainer = p.primary,
        onSecondaryContainer = p.primaryInk,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
