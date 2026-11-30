package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.ExplorerData
import io.github.chinmay28.bip39explorer.core.Family
import io.github.chinmay28.bip39explorer.core.Relations
import io.github.chinmay28.bip39explorer.core.Tree

/**
 * The same graph, unrolled as far down as you care to go —
 * apps/web/src/components/Tree.tsx. The rows come from core [Tree], so a
 * branch opens onto the same words, in the same order, as the page.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TreeView(
    data: ExplorerData,
    index: Int,
    depth: Int,
    coherent: Boolean,
    unfolded: Set<String>,
    onSelect: (Int) -> Unit,
    onToggleFold: (String) -> Unit,
    onSetDepth: (Int) -> Unit,
    onToggleCoherent: () -> Unit,
) {
    val p = LocalPalette.current
    val tree = remember(data, index, unfolded, coherent) { Tree.rows(data.graph, index, unfolded, coherent) }

    Panel {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SmallCaps("Tree", Modifier.align(Alignment.CenterVertically).padding(end = 8.dp))
            for (d in Tree.DEPTHS) Chip("$d deep", pressed = depth == d) { onSetDepth(d) }
            Spacer(Modifier.width(6.dp))
            Chip("stay on topic", pressed = coherent, toggle = true, onClick = onToggleCoherent)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Column(Modifier.padding(top = 4.dp, bottom = 6.dp)) {
            for (row in tree.rows) {
                val relation = row.edge?.relation
                val family = relation?.let(Relations::familyOf) ?: Family.IDENTITY
                val label = relation?.let(data.index::relationLabel) ?: "you are here"
                val score = row.edge?.score ?: 100
                val word = data.words[row.index]
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 42.dp)
                        .then(if (row.depth == 0) Modifier.background(p.primary.copy(alpha = 0.15f)) else Modifier)
                        .padding(start = (6.4f + row.depth * 15.2f).dp, end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.width(3.dp).height(27.dp).clip(RoundedCornerShape(2.dp)).background(p.family(family)))
                    Box(
                        Modifier
                            .size(32.dp)
                            .alpha(if (row.leaf) 0f else 1f)
                            .clip(RoundedCornerShape(6.dp))
                            .then(
                                if (row.leaf) Modifier else Modifier
                                    .clickable { onToggleFold(row.key) }
                                    .semantics {
                                        role = Role.Button
                                        contentDescription = "${if (row.open) "Collapse" else "Expand"} $word"
                                        stateDescription = if (row.open) "expanded" else "collapsed"
                                    },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (row.open) "▾" else "▸", fontSize = 12.sp, color = p.muted)
                    }
                    Text(
                        word,
                        Modifier.clip(RoundedCornerShape(4.dp)).clickable { onSelect(row.index) }.padding(vertical = 6.dp, horizontal = 2.dp),
                        fontFamily = Mono, fontSize = 14.7.sp, color = p.text,
                    )
                    RelationChip(label, family)
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.border)
                            .semantics { contentDescription = "strength $score of 100" },
                    ) {
                        Box(Modifier.fillMaxWidth(score / 100f).fillMaxHeight().clip(RoundedCornerShape(999.dp)).background(p.family(family)))
                    }
                }
            }
        }
        if (tree.truncated) {
            Note("Stopped at ${Tree.MAX_ROWS} rows — fold a branch or re-centre to see further.")
        }
        Text(
            buildAnnotatedString {
                append("Every branch keeps walking outward — a word never reappears inside its own subtree. ")
                if (coherent) {
                    append("From the third level down, children are ranked by how much they still share with ")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(data.words[index]) }
                    append(", so a branch does not quietly change the subject.")
                } else {
                    append("Every level is ranked by raw link strength, so deep branches drift.")
                }
                append(" Tap a word to make it the centre.")
            },
            Modifier.padding(horizontal = 11.dp, vertical = 8.dp), fontSize = 12.sp, color = p.muted,
        )
    }
}

@Composable
fun Note(text: String) {
    Text(text, Modifier.padding(horizontal = 11.dp, vertical = 8.dp), fontSize = 12.sp, color = LocalPalette.current.muted)
}

/** `.chipset button`: filled when pressed; the toggle is outlined instead, so it never reads as a fifth depth. */
@Composable
fun Chip(text: String, pressed: Boolean, toggle: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(999.dp)
    val (bg, fg, border) = when {
        pressed && toggle -> Triple(p.surface, p.family(Family.IDENTITY), p.family(Family.IDENTITY))
        pressed -> Triple(p.primary, p.primaryInk, p.primary)
        else -> Triple(p.surface, p.muted, p.border)
    }
    Text(
        text,
        Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, border, shape)
            .clickable(onClick = onClick)
            .semantics { stateDescription = if (pressed) "on" else "off" }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        fontSize = 12.sp, color = fg, fontWeight = if (pressed) FontWeight.SemiBold else FontWeight.Normal,
    )
}
