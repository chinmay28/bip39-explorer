package io.github.chinmay28.bip39explorer.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * The map's geometry — the scene apps/web/src/components/Orbit.tsx lays out,
 * computed here so the phone draws the same picture as the page: one word at
 * the centre, its relations on spokes at fixed angles, any spoke node
 * openable into a fan of three. Laid out by hand, never by a simulation, so
 * the same word always draws the same map.
 *
 * Coordinates are the SVG's user units, centre at (0, 0); [ViewBox] frames
 * what was drawn.
 */
object Orbit {
    val SPOKE_ANGLES: Map<Int, List<Double>> = mapOf(
        1 to listOf(0.0),
        2 to listOf(-32.0, 148.0),
        3 to listOf(-90.0, 30.0, 150.0),
        4 to listOf(-42.0, 42.0, 138.0, 222.0),
        5 to listOf(-90.0, -20.0, 52.0, 128.0, 200.0),
        6 to listOf(-90.0, -34.0, 34.0, 90.0, 146.0, 214.0),
    )

    data class Metrics(
        val minWidth: Double, val rx: Double, val ry: Double, val spokes: Int, val perSpoke: Int,
        val font: Double, val centre: Double, val label: Double, val charWidth: Double, val pad: Double,
        val pillHeight: Double, val rowHeight: Double, val hit: Double,
    )

    /** A phone gets a portrait frame, tighter rings and four spokes rather than six. */
    fun metricsFor(narrow: Boolean): Metrics =
        if (narrow) {
            Metrics(340.0, 104.0, 152.0, 4, 3, 12.5, 18.0, 9.4, 7.55, 9.0, 26.0, 29.0, 16.0)
        } else {
            Metrics(560.0, 176.0, 126.0, 6, 4, 12.5, 21.0, 8.6, 7.55, 10.0, 23.0, 24.0, 13.0)
        }

    data class Pill(
        val key: String, val word: String, val index: Int, val x: Double, val y: Double,
        val half: Double, val height: Double, val family: Family, val opacity: Double,
        val title: String,
        /** Children are outlined and dashed — a different rank of thing. */
        val child: Boolean,
    ) {
        fun contains(px: Double, py: Double) = px >= x - half && px <= x + half && py >= y - height / 2 && py <= y + height / 2
    }

    data class Spoke(
        val key: String, val label: String, val family: Family, val labelX: Double, val labelY: Double,
        val x1: Double, val y1: Double, val x2: Double, val y2: Double,
    )

    data class Toggle(
        val index: Int, val word: String, val x: Double, val y: Double, val family: Family,
        val open: Boolean, val radius: Double, val hit: Double,
    ) {
        fun contains(px: Double, py: Double) = (px - x) * (px - x) + (py - y) * (py - y) <= hit * hit
    }

    data class Link(val key: String, val x1: Double, val y1: Double, val x2: Double, val y2: Double, val family: Family)

    data class ViewBox(val x: Double, val y: Double, val width: Double, val height: Double)

    data class Scene(
        val pills: List<Pill>, val spokes: List<Spoke>, val toggles: List<Toggle>, val links: List<Link>,
        val halfW: Double, val empty: Boolean, val shownGroups: Int, val totalGroups: Int,
        val viewBox: ViewBox, val metrics: Metrics,
    ) {
        /** What a tap at (x, y) in scene units lands on: a toggle first, as on the page (it is drawn on top). */
        fun hitAt(x: Double, y: Double): Target? {
            toggles.lastOrNull { it.contains(x, y) }?.let { return Target.ToggleOpen(it.index) }
            pills.lastOrNull { it.contains(x, y) }?.let { return Target.Select(it.index) }
            return null
        }
    }

    sealed interface Target {
        data class Select(val index: Int) : Target
        data class ToggleOpen(val index: Int) : Target
    }

    /** The frame is measured from what was actually drawn. */
    private class Frame {
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY

        fun add(x: Double, y: Double) {
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (y < minY) minY = y
            if (y > maxY) maxY = y
        }

        fun viewBox(padding: Double, minWidth: Double): ViewBox {
            var width = maxX - minX + padding * 2
            val height = maxY - minY + padding * 2
            var x = minX - padding
            val y = minY - padding
            if (width < minWidth) {
                x -= (minWidth - width) / 2
                width = minWidth
            }
            return ViewBox(x, y, width, height)
        }
    }

    fun scene(
        index: SemanticIndex,
        graph: Graph,
        word: Int,
        narrow: Boolean,
        opened: Set<Int>,
        coherent: Boolean,
    ): Scene {
        val m = metricsFor(narrow)
        val words = index.words
        val frame = Frame()
        val pills = ArrayList<Pill>()
        val spokes = ArrayList<Spoke>()
        val toggles = ArrayList<Toggle>()
        val links = ArrayList<Link>()

        val centre = words[word]
        val allGroups = Graphs.groupsFor(graph, word, m.perSpoke, index::relationRank)
        val groups = allGroups.take(m.spokes)
        val rootSet = Graphs.strongNeighbours(graph, word)

        val claimed = HashSet<Int>().apply { add(word) }
        for (group in groups) for (edge in group.shown) claimed.add(edge.to)

        val halfW = max(70.0, (centre.length * m.centre * 0.62) / 2 + 24)
        frame.add(-halfW, -31.0)
        frame.add(halfW, 31.0)

        val angles = SPOKE_ANGLES[groups.size].orEmpty()
        groups.forEachIndexed { i, group ->
            val radians = angles[i] * PI / 180
            val cx = cos(radians) * m.rx
            val cy = sin(radians) * m.ry
            val family = Relations.familyOf(group.relation)
            val spread = ((group.shown.size - 1) * m.rowHeight) / 2
            val hidden = group.edges.size - group.shown.size
            val label = index.relationLabel(group.relation) + if (hidden > 0) " +$hidden" else ""

            spokes.add(
                Spoke(
                    key = group.relation, label = label, family = family,
                    labelX = cx, labelY = cy - spread - 19,
                    x1 = cos(radians) * halfW * 0.95, y1 = sin(radians) * 38,
                    x2 = cx * 0.78, y2 = cy * 0.78,
                ),
            )
            val labelHalf = (label.length * m.label * 0.72) / 2
            frame.add(cx - labelHalf, cy - spread - 26)
            frame.add(cx + labelHalf, cy - spread - 26)

            group.shown.forEachIndexed { k, edge ->
                val y = cy - spread + k * m.rowHeight
                val child = words[edge.to]
                val half = (child.length * m.charWidth) / 2 + m.pad
                val isOpen = edge.to in opened

                if (isOpen) {
                    // The fan stays inside this spoke's sector, far enough out to
                    // clear the spoke's caption. One branch at a time is the point.
                    val kids = Graphs.childrenOf(graph, edge.to, 2, claimed, if (coherent) rootSet else null).take(3)
                    kids.forEachIndexed { j, kid ->
                        claimed.add(kid.to)
                        val offset = ((j - (kids.size - 1) / 2.0) * 15 * PI) / 180
                        val kx = cos(radians + offset) * m.rx * 2.05
                        val ky = sin(radians + offset) * m.ry * 1.95
                        val kidWord = words[kid.to]
                        val kidHalf = (kidWord.length * m.charWidth * 0.9) / 2 + m.pad - 2
                        val kidFamily = Relations.familyOf(kid.relation)
                        links.add(Link("${edge.to}-${kid.to}", cx, y, kx, ky, kidFamily))
                        pills.add(
                            Pill(
                                key = "kid-${edge.to}-${kid.to}", word = kidWord, index = kid.to,
                                x = kx, y = ky, half = kidHalf, height = 22.0, family = kidFamily, opacity = 1.0,
                                title = "$kidWord — ${index.relationLabel(kid.relation)} $child — ${kid.score}/100",
                                child = true,
                            ),
                        )
                        frame.add(kx - kidHalf, ky - 11)
                        frame.add(kx + kidHalf, ky + 11)
                    }
                }

                pills.add(
                    Pill(
                        key = "pill-${edge.to}", word = child, index = edge.to,
                        x = cx, y = y, half = half, height = m.pillHeight, family = family,
                        // A 98 is a fact and a 26 is a hunch; the map should not
                        // present them identically.
                        opacity = 0.42 + 0.58 * (edge.score / 100.0),
                        title = "$child — ${index.relationLabel(group.relation)} — ${edge.score}/100 — ${SemanticIndex.sourceName(edge.mask)}",
                        child = false,
                    ),
                )
                toggles.add(Toggle(edge.to, child, cx + half + 10, y, family, isOpen, 9.0, m.hit))
                frame.add(cx - half, y - m.pillHeight / 2)
                frame.add(cx + half + 10 + m.hit, y + m.pillHeight / 2)
            }
        }

        if (groups.isEmpty()) frame.add(-150.0, -70.0)

        return Scene(
            pills, spokes, toggles, links, halfW,
            empty = groups.isEmpty(),
            shownGroups = groups.size,
            totalGroups = allGroups.size,
            viewBox = frame.viewBox(16.0, m.minWidth),
            metrics = m,
        )
    }
}
