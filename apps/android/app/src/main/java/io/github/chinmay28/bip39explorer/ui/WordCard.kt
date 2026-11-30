package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.ExplorerData
import io.github.chinmay28.bip39explorer.core.Bits
import io.github.chinmay28.bip39explorer.core.Family
import io.github.chinmay28.bip39explorer.core.Graphs

/**
 * What is known about the word itself — apps/web/src/components/WordCard.tsx:
 * its definition, its place in the list, its topic, and the words the graph
 * reaches indirectly.
 *
 * The bits stop at the word. Index, hex and its eleven bits are the whole of
 * the entropy story — anything phrase-level would mean a field people put
 * real words into, and there is deliberately nowhere to do that.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordCard(data: ExplorerData, index: Int, onSelect: (Int) -> Unit) {
    val p = LocalPalette.current
    val entry = data.index.entries[index]
    val word = data.words[index]
    val topic = entry.topic?.let { data.index.topics.getOrNull(it) }
    val alsoSee = Graphs.twoStepsOut(data.graph, index)
    val pos = Bits.partOfSpeech(entry.pos)

    Panel(Modifier.padding(top = 14.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp).background(p.primary))
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(word, fontFamily = Mono, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = p.text, lineHeight = 28.sp)
            Text(
                entry.gloss ?: "No dictionary entry — this word postdates every source corpus.",
                fontSize = 13.5.sp, color = if (entry.gloss == null) p.muted else p.text,
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Fact("index", "$index of 2047")
                Fact("11 bits", Bits.toBits(index))
                Fact("hex", Bits.toHex(index))
                Fact("prefix", word.take(4))
                if (pos != null) Fact("part", pos)
                Fact("links", data.graph[index].size.toString())
            }

            if (topic != null) {
                // The web shows the topic in the "loosely related" colours: a
                // topic is a community of loosely related words.
                Text(
                    "topic · ${topic.label} · ${topic.size}",
                    Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(p.familyBg(Family.LINK))
                        .clickable { data.index.at[topic.label]?.let(onSelect) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    fontSize = 11.7.sp, fontWeight = FontWeight.SemiBold, color = p.family(Family.LINK),
                )
            }

            if (alsoSee.isNotEmpty()) {
                Column {
                    SmallCaps("Two steps out")
                    FlowRow(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (other in alsoSee) WordPill(data.words[other]) { onSelect(other) }
                    }
                    Text(
                        "Not linked to $word directly — reached through the company they share.",
                        Modifier.padding(top = 6.dp), fontSize = 11.5.sp, color = p.muted,
                    )
                }
            }

            Text(
                buildAnnotatedString {
                    append("No other word in the list begins ")
                    withStyle(SpanStyle(fontFamily = Mono)) { append(word.take(4)) }
                    append(".")
                },
                fontSize = 11.5.sp, color = p.muted,
            )
            Text("Never type a real seed phrase into anything.", fontSize = 11.5.sp, color = p.muted)
        }
    }
}

@Composable
private fun Fact(name: String, value: String) {
    val p = LocalPalette.current
    Row {
        Text(name, Modifier.width(64.dp), fontSize = 12.sp, color = p.muted)
        Text(value, fontFamily = Mono, fontSize = 12.sp, color = p.text)
    }
}
