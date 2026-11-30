package io.github.chinmay28.bip39explorer.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * The web client's line icons (24×24, stroke 2, round caps), from the same
 * SVG path data as apps/web/src/components/Chrome.tsx, so the tab bar reads
 * the same. Tinted by the Icon that draws them.
 */
object Glyphs {
    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            for (d in paths) {
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Map = stroke("map", "M12 2v5m0 10v5M2 12h5m10 0h5M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z")
    val Tree = stroke("tree", "M4 4v11a2 2 0 0 0 2 2h4M4 8h6M10 19h10M10 15h10M10 11h10")
    val Path = stroke("path", "M5 5a2 2 0 1 0 0 4 2 2 0 0 0 0-4zm14 10a2 2 0 1 0 0 4 2 2 0 0 0 0-4zM7 7h6a3 3 0 0 1 3 3v5")
    val Search = stroke("search", "M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14z", "m20 20-3.5-3.5")
    val About = stroke("about", "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18z", "M12 11v5M12 8h.01")

    /** A screen with a stand: "my server", opened in the browser. */
    val Server = stroke("server", "M3 4h18v12H3z", "M8 20h8M12 16v4")
}
