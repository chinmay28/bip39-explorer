package io.github.chinmay28.bip39explorer.core

/**
 * The web client's colour tokens (apps/web/src/styles.css), light and dark,
 * for the native explorer to paint with. WebTokensTest reads the stylesheet
 * and fails if any value here has drifted from it, so the phone's seven
 * relation hues are the page's seven, not a lookalike.
 *
 * Keys are the CSS custom-property names without the leading `--`.
 */
object WebTokens {
    val LIGHT: Map<String, String> = mapOf(
        "bg" to "#fafafa",
        "surface" to "#ffffff",
        "sunk" to "#f1f3f2",
        "text" to "#1a1a1a",
        "muted" to "#6b7280",
        "border" to "#e5e7eb",
        "primary" to "#4ecdc4",
        "primary-ink" to "#06403b",
        "fam-identity" to "#0d8579",
        "fam-identity-bg" to "#dcf2f0",
        "fam-hierarchy" to "#4a4ec6",
        "fam-hierarchy-bg" to "#e4e5fb",
        "fam-part" to "#7a3cc4",
        "fam-part-bg" to "#efe4fb",
        "fam-use" to "#97620a",
        "fam-use-bg" to "#fbefd6",
        "fam-contrast" to "#b32d5e",
        "fam-contrast-bg" to "#fbe1ea",
        "fam-link" to "#17784a",
        "fam-link-bg" to "#dcf1e6",
        "fam-assoc" to "#3f6f96",
        "fam-assoc-bg" to "#e0ecf6",
    )

    /** `prefers-color-scheme: dark`: the light set with these redefined. */
    val DARK: Map<String, String> = LIGHT + mapOf(
        "bg" to "#18181b",
        "surface" to "#232327",
        "sunk" to "#1f1f23",
        "text" to "#f4f4f5",
        "muted" to "#a1a1aa",
        "border" to "#3f3f46",
        "fam-identity" to "#5fd8ce",
        "fam-identity-bg" to "#0d2c2a",
        "fam-hierarchy" to "#9ba0f7",
        "fam-hierarchy-bg" to "#1c1e3d",
        "fam-part" to "#c497f3",
        "fam-part-bg" to "#2a1c3c",
        "fam-use" to "#ecb552",
        "fam-use-bg" to "#33260c",
        "fam-contrast" to "#f08bb0",
        "fam-contrast-bg" to "#3a1526",
        "fam-link" to "#62cf95",
        "fam-link-bg" to "#0f2c1e",
        "fam-assoc" to "#8ec2e8",
        "fam-assoc-bg" to "#12283a",
    )

    /** `#rrggbb` as an opaque ARGB int. */
    fun argb(hex: String): Int {
        require(hex.length == 7 && hex[0] == '#') { "not #rrggbb: $hex" }
        return (0xFF000000.toInt()) or hex.substring(1).toInt(16)
    }
}
