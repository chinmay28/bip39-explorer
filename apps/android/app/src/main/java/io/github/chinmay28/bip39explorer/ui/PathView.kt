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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.ExplorerData
import io.github.chinmay28.bip39explorer.core.PathQuery
import io.github.chinmay28.bip39explorer.core.PathResult
import io.github.chinmay28.bip39explorer.core.Relations
import io.github.chinmay28.bip39explorer.core.SemanticIndex
import java.util.Locale

/** How any two of the 2048 are connected — apps/web/src/components/PathFinder.tsx. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PathView(
    data: ExplorerData,
    from: Int,
    draft: String,
    target: String,
    onDraft: (String) -> Unit,
    onTarget: (String) -> Unit,
    onSelect: (Int) -> Unit,
) {
    val p = LocalPalette.current
    val result = remember(data, from, target) { PathQuery.resolve(data.graph, data.words, data.index.at, data.soundGroups, from, target) }
    val suggestion = PathQuery.suggestion(data.words, from)
    fun choose(word: String) {
        onDraft(word)
        onTarget(word)
    }

    Panel {
        SmallCaps("Path", Modifier.padding(horizontal = 11.dp, vertical = 10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(data.words[from], fontFamily = Mono, fontSize = 13.sp, color = p.muted)
                Text("→", fontSize = 13.sp, color = p.muted)
                WordField(
                    value = draft,
                    onValueChange = onDraft,
                    placeholder = "second word",
                    label = "Second word",
                    onGo = { onTarget(draft) },
                    modifier = Modifier.weight(1f),
                    background = p.bg,
                )
                Text(
                    "Find",
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(p.primary)
                        .clickable { onTarget(draft) }
                        .padding(horizontal = 15.dp, vertical = 9.dp),
                    color = p.primaryInk, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                )
            }

            when (result) {
                PathResult.Idle -> FlowRow(verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Summary("Name a second word and the app finds the strongest chain of relations joining the two. Try")
                    WordPill(suggestion) { choose(suggestion) }
                }
                is PathResult.Unknown -> FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Summary("${result.typed} is not in the list." + if (result.nearest != null) " Did you mean" else "")
                    result.nearest?.let { nearest -> WordPill(nearest) { choose(nearest) } }
                }
                PathResult.Same -> Summary("That is the word you are standing on.")
                is PathResult.Unreachable -> Summary("Nothing reaches ${result.typed} — it has no semantic links at all.")
                is PathResult.Chain -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Node(data.words[from]) { onSelect(from) }
                        for (step in result.steps) {
                            val family = Relations.familyOf(step.edge.relation)
                            Row(
                                Modifier.padding(start = 18.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.width(2.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(p.border))
                                RelationChip(data.index.relationLabel(step.edge.relation), family)
                                Text("${step.edge.score}/100 · ${SemanticIndex.sourceName(step.edge.mask)}", fontSize = 11.5.sp, color = p.muted)
                            }
                            Node(data.words[step.word]) { onSelect(step.word) }
                        }
                    }
                    val n = result.steps.size
                    Summary(
                        "$n step${if (n == 1) "" else "s"}, combined strength " +
                            String.format(Locale.ROOT, "%.1f", result.strength * 100) +
                            " of 100. Dijkstra over −log(strength), so a longer chain of certainties beats a short guess.",
                    )
                }
            }
        }
    }
}

@Composable
private fun Summary(text: String) {
    Text(text, fontSize = 12.5.sp, color = LocalPalette.current.muted)
}

@Composable
private fun Node(word: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(8.dp)
    Text(
        word,
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.sunk)
            .border(1.dp, p.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.text,
    )
}
