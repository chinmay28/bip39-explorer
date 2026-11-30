package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.ExplorerData
import io.github.chinmay28.bip39explorer.core.Bits
import io.github.chinmay28.bip39explorer.core.Family
import io.github.chinmay28.bip39explorer.core.Orbit

/**
 * The map — apps/web/src/components/Orbit.tsx drawn natively. The geometry
 * is core [Orbit]'s, the page's layout to the unit, so the same word draws the
 * same picture; this only paints it, scaled to the width it is given, and
 * turns taps back into scene coordinates. Tapping a word re-centres on it;
 * tapping its + opens its own links. The Tree is the same graph as rows, for
 * a screen reader.
 */
@Composable
fun MapView(data: ExplorerData, index: Int, narrow: Boolean, opened: Set<Int>, coherent: Boolean, onSelect: (Int) -> Unit, onToggleOpen: (Int) -> Unit) {
    val p = LocalPalette.current
    val scene = remember(data, index, narrow, opened, coherent) { Orbit.scene(data.index, data.graph, index, narrow, opened, coherent) }
    val measurer = rememberTextMeasurer(cacheSize = 64)
    val density = LocalDensity.current
    val vb = scene.viewBox
    val word = data.words[index]

    Panel {
        Row(Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallCaps("Map", Modifier.padding(end = 10.dp))
            Text(
                if (scene.totalGroups > scene.shownGroups) "${scene.shownGroups} of ${scene.totalGroups} relations — Tree shows every one"
                else "tap + to open a word’s own links",
                fontSize = 12.sp, color = p.muted,
            )
        }
        Box(Modifier.fillMaxWidth().padding(6.dp), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .widthIn(max = 768.dp)
                    .fillMaxWidth()
                    .aspectRatio((vb.width / vb.height).toFloat())
                    .semantics { contentDescription = "Relation map for $word" }
                    .pointerInput(scene) {
                        detectTapGestures { tap ->
                            val s = size.width / vb.width
                            when (val target = scene.hitAt(vb.x + tap.x / s, vb.y + tap.y / s)) {
                                is Orbit.Target.Select -> onSelect(target.index)
                                is Orbit.Target.ToggleOpen -> onToggleOpen(target.index)
                                null -> Unit
                            }
                        }
                    },
            ) {
                drawScene(scene, word, index, p, measurer, density)
            }
        }
    }
}

private fun DrawScope.drawScene(scene: Orbit.Scene, word: String, index: Int, p: Palette, measurer: TextMeasurer, density: Density) {
    val vb = scene.viewBox
    val m = scene.metrics
    val s = (size.width / vb.width).toFloat()
    fun px(x: Double) = ((x - vb.x) * s).toFloat()
    fun py(y: Double) = ((y - vb.y) * s).toFloat()
    fun at(x: Double, y: Double) = Offset(px(x), py(y))

    /** SVG text: anchored at its middle, sitting on its baseline. */
    fun text(t: String, x: Double, y: Double, sizeUnits: Double, color: Color, mono: Boolean, bold: Boolean = false, tracking: Double = 0.0, halo: Color? = null) {
        val style = TextStyle(
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontSize = with(density) { (sizeUnits * s).toFloat().toSp() },
            letterSpacing = with(density) { (tracking * s).toFloat().toSp() },
            color = color,
        )
        val layout = measurer.measure(t, style)
        val topLeft = Offset(px(x) - layout.size.width / 2f, py(y) - layout.firstBaseline)
        if (halo != null) {
            // paint-order: stroke — a halo in the surface colour, so a caption
            // stays legible where a spoke runs under it.
            drawText(layout, color = halo, topLeft = topLeft, drawStyle = Stroke(width = 3.5f * s, join = StrokeJoin.Round))
        }
        drawText(layout, topLeft = topLeft)
    }

    for (spoke in scene.spokes) {
        drawLine(
            p.family(spoke.family).copy(alpha = 0.6f), at(spoke.x1, spoke.y1), at(spoke.x2, spoke.y2),
            strokeWidth = 1.25f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f * s, 3f * s)),
        )
    }
    for (link in scene.links) {
        drawLine(
            p.family(link.family).copy(alpha = 0.45f), at(link.x1, link.y1), at(link.x2, link.y2),
            strokeWidth = 1f * s, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * s, 3f * s)),
        )
    }

    // The centre: the word, its index and its eleven bits.
    val identity = p.family(Family.IDENTITY)
    val topLeft = at(-scene.halfW, -31.0)
    val box = Size((scene.halfW * 2 * s).toFloat(), 62f * s)
    drawRoundRect(p.familyBg(Family.IDENTITY), topLeft, box, CornerRadius(15f * s))
    drawRoundRect(identity, topLeft, box, CornerRadius(15f * s), style = Stroke(1.6f * s))
    text(word, 0.0, -2.0, m.centre, identity, mono = true, bold = true)
    text("#${Bits.padIndex(index)} · ${Bits.toBits(index)}", 0.0, 17.0, 9.5, p.muted, mono = true)

    if (scene.empty) text("No semantic neighbours — see the letters below.", 0.0, -58.0, 12.0, p.muted, mono = false)

    for (spoke in scene.spokes) {
        text(spoke.label.uppercase(), spoke.labelX, spoke.labelY, m.label, p.family(spoke.family), mono = false, bold = true, tracking = 1.2, halo = p.surface)
    }

    for (pill in scene.pills) {
        val color = p.family(pill.family)
        val tl = at(pill.x - pill.half, pill.y - pill.height / 2)
        val sz = Size((pill.half * 2 * s).toFloat(), (pill.height * s).toFloat())
        val r = CornerRadius((pill.height / 2 * s).toFloat())
        val alpha = pill.opacity.toFloat()
        drawRoundRect(if (pill.child) p.surface else p.familyBg(pill.family), tl, sz, r, alpha = alpha)
        drawRoundRect(
            color, tl, sz, r, alpha = alpha,
            style = Stroke(1f * s, pathEffect = if (pill.child) PathEffect.dashPathEffect(floatArrayOf(3f * s, 2f * s)) else null),
        )
        text(pill.word, pill.x, pill.y + if (pill.child) 3.8 else 4.0, if (pill.child) m.font * 0.9 else m.font, color, mono = true)
    }

    for (toggle in scene.toggles) {
        val color = p.family(toggle.family)
        val c = at(toggle.x, toggle.y)
        drawCircle(p.surface, (toggle.radius * s).toFloat(), c)
        drawCircle(color, (toggle.radius * s).toFloat(), c, style = Stroke(1f * s))
        text(if (toggle.open) "−" else "+", toggle.x, toggle.y + 3.8, 12.0, color, mono = true, bold = true)
    }
}
