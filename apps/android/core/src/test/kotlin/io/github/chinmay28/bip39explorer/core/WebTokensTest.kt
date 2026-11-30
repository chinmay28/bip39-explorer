package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The phone's colours are the page's: read apps/web/src/styles.css and compare. */
class WebTokensTest {
    private val css = Repo.file("apps/web/src/styles.css").readText()

    private fun block(selector: String): Map<String, String> {
        val start = css.indexOf("$selector {")
        assertTrue("no $selector block", start >= 0)
        val body = css.substring(start, css.indexOf('}', start))
        return Regex("""--([a-z0-9-]+):\s*(#[0-9a-fA-F]{6})\s*;""").findAll(body)
            .associate { it.groupValues[1] to it.groupValues[2].lowercase() }
    }

    @Test fun lightTokensMatchTheStylesheet() {
        val light = block(":root")
        for ((name, value) in WebTokens.LIGHT) assertEquals(name, light[name], value)
    }

    @Test fun darkTokensMatchTheStylesheet() {
        val dark = block(""":root[data-theme="dark"]""")
        for ((name, value) in dark) assertEquals(name, value, WebTokens.DARK[name])
    }

    @Test fun everyFamilyHasAHueAndABackgroundInBothThemes() {
        for (family in Family.entries) {
            for (set in listOf(WebTokens.LIGHT, WebTokens.DARK)) {
                assertTrue(family.name, "fam-${family.token}" in set)
                assertTrue(family.name, "fam-${family.token}-bg" in set)
            }
        }
        val light = block(":root")
        val webFamilies = light.keys.filter { it.startsWith("fam-") && !it.endsWith("-bg") }.toSet()
        assertEquals(webFamilies, Family.entries.map { "fam-${it.token}" }.toSet())
    }

    @Test fun argbIsOpaque() {
        assertEquals(0xFF4ECDC4.toInt(), WebTokens.argb("#4ecdc4"))
    }
}
