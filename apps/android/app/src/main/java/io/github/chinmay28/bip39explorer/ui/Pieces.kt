package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.core.Family
import io.github.chinmay28.bip39explorer.core.Hit
import io.github.chinmay28.bip39explorer.core.LetterGroup
import io.github.chinmay28.bip39explorer.core.Letters

/*
 * The furniture around the three views, one composable per piece of
 * apps/web/src/components/Chrome.tsx and WordCard.tsx, with the same class
 * of look: 12dp radius panels on a surface, a hairline border, monospace for
 * every word and number.
 */

private val PillShape = RoundedCornerShape(999.dp)

/** `.panel`: a bordered surface with the web's soft shadow. */
@Composable
fun Panel(modifier: Modifier = Modifier, background: Color? = null, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column(
        modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(Radius))
            .clip(RoundedCornerShape(Radius))
            .background(background ?: p.surface)
            .border(1.dp, p.border, RoundedCornerShape(Radius)),
    ) { content() }
}

/** `.panel__title` / `.card__sub`: small, bold, tracked-out capitals. */
@Composable
fun SmallCaps(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(), modifier,
        fontSize = 10.sp, letterSpacing = 1.3.sp, fontWeight = FontWeight.Bold, color = LocalPalette.current.muted,
    )
}

/** `.pill`: a word to go to. */
@Composable
fun WordPill(word: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Text(
        word,
        Modifier
            .clip(PillShape)
            .background(p.surface)
            .border(1.dp, p.border, PillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        fontFamily = Mono, fontSize = 13.sp, color = p.text,
    )
}

/** `.tree__rel`: a relation's label in its family's colours. */
@Composable
fun RelationChip(label: String, family: Family, fontSize: TextUnit = 10.7.sp) {
    val p = LocalPalette.current
    Text(
        label,
        Modifier
            .clip(PillShape)
            .background(p.familyBg(family))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = p.family(family), maxLines = 1,
    )
}

/** A word field: monospace, no capitals, no autocorrect, and (PrivateKeyboard) no learning. */
@Composable
fun WordField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    background: Color? = null,
) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    BasicTextField(
        value = value,
        // One word's worth of letters: the explorer has no use for more, and
        // a field that took a row of words is exactly what it must not have.
        onValueChange = { onValueChange(it.take(MAX_QUERY)) },
        modifier = modifier.semantics { contentDescription = label },
        singleLine = true,
        textStyle = TextStyle(fontFamily = Mono, fontSize = 16.sp, color = p.text),
        cursorBrush = SolidColor(p.text),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Go,
        ),
        keyboardActions = KeyboardActions(onGo = { onGo(); focus.clearFocus() }),
        decorationBox = { inner ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(if (background == null) Radius else 8.dp))
                    .background(background ?: p.surface)
                    .border(1.dp, p.border, RoundedCornerShape(if (background == null) Radius else 8.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                leading?.invoke()
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, fontFamily = Mono, fontSize = 16.sp, color = p.muted)
                    inner()
                }
                trailing?.invoke()
            }
        },
    )
}

/** Longer than any BIP-39 word with room for a typo; the words top out at eight letters. */
const val MAX_QUERY = 24

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchBlock(query: String, hits: List<Hit>, limit: Int, onQuery: (String) -> Unit, onSelect: (String) -> Unit, onSubmit: () -> Unit) {
    val p = LocalPalette.current
    val normalised = Letters.normalise(query)
    WordField(
        value = query,
        onValueChange = onQuery,
        placeholder = "search 2048 words",
        label = "Search the BIP-39 word list",
        onGo = onSubmit,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp).shadow(1.dp, RoundedCornerShape(Radius)),
        leading = { Icon(Glyphs.Search, contentDescription = null, tint = p.muted, modifier = Modifier.size(17.dp)) },
        trailing = {
            Text(if (query.isNotEmpty()) "${hits.size} / 2048" else "2048 words", fontFamily = Mono, fontSize = 11.5.sp, color = p.muted)
        },
    )
    if (query.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (hits.isEmpty()) Text("Nothing matches. Try fewer letters.", fontSize = 13.sp, color = p.muted)
        for (hit in hits.take(limit)) {
            val at = if (normalised.isEmpty()) -1 else hit.word.indexOf(normalised)
            val label = buildAnnotatedString {
                if (at < 0) {
                    append(hit.word)
                } else {
                    append(hit.word.substring(0, at))
                    withStyle(SpanStyle(background = p.primary.copy(alpha = 0.4f))) { append(hit.word.substring(at, at + normalised.length)) }
                    append(hit.word.substring(at + normalised.length))
                }
                withStyle(SpanStyle(color = p.muted, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Default)) { append("  ${hit.why}") }
            }
            Text(
                label,
                Modifier
                    .clip(PillShape)
                    .background(p.surface)
                    .border(1.dp, p.border, PillShape)
                    .clickable { onSelect(hit.word) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                fontFamily = Mono, fontSize = 13.5.sp, color = p.text,
            )
        }
        if (hits.size > limit) Text("+${hits.size - limit} more", Modifier.align(Alignment.CenterVertically), fontSize = 13.sp, color = p.muted)
    }
}

@Composable
fun TrailRow(trail: List<Int>, words: List<String>, onStep: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("TRAIL", fontSize = 9.6.sp, letterSpacing = 1.25.sp, color = p.muted, modifier = Modifier.padding(end = 4.dp))
        trail.forEachIndexed { position, index ->
            if (position > 0) Text("›", color = p.muted, fontFamily = Mono, fontSize = 12.sp)
            val last = position == trail.lastIndex
            Text(
                words[index],
                Modifier.clip(RoundedCornerShape(4.dp)).clickable { onStep(position) }.padding(horizontal = 5.dp, vertical = 6.dp),
                fontFamily = Mono, fontSize = 12.sp,
                color = if (last) p.text else p.muted, fontWeight = if (last) FontWeight.Bold else FontWeight.Normal,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LettersBlock(groups: List<LetterGroup>, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Panel(Modifier.padding(top = 14.dp), background = p.sunk) {
        Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallCaps("Letters and sound — computed live, not from the index")
            if (groups.isEmpty()) Text("Nothing in the list looks or sounds like this one.", fontSize = 11.7.sp, color = p.muted)
            for (group in groups) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(group.kind, fontSize = 11.7.sp, color = p.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (word in group.words.take(18)) WordPill(word) { onSelect(word) }
                        if (group.words.size > 18) {
                            Text("+${group.words.size - 18}", Modifier.align(Alignment.CenterVertically), fontSize = 11.7.sp, color = p.muted)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Legend() {
    val p = LocalPalette.current
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (family in Family.entries) {
            Row(
                Modifier.clip(PillShape).background(p.familyBg(family)).padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(p.family(family)))
                Spacer(Modifier.width(5.dp))
                Text(family.label, fontSize = 10.9.sp, fontWeight = FontWeight.SemiBold, color = p.family(family))
            }
        }
    }
}

@Composable
fun Footnote(sha: String, links: Int, perWord: String) {
    val p = LocalPalette.current
    val code = SpanStyle(fontFamily = Mono)
    Column(Modifier.fillMaxWidth().padding(top = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = p.text)) { append("Everything here runs offline.") }
                append(" The relation graph is precomputed — WordNet 3.0, ConceptNet 5.7 and ConceptNet Numberbatch 19.08, fused into ")
                withStyle(code) { append("data/semantic-index.json") }
                append(" and carried inside this app. Walking it to any depth, finding the strongest path between two words, ranking two-step neighbours, and all the letter and sound matching happen on this phone. No server, no model, no network request — the app holds no network permission at all.")
            },
            Modifier.padding(top = 14.dp), fontSize = 11.7.sp, color = p.muted,
        )
        Text(
            buildAnnotatedString {
                append("Word list ")
                withStyle(code) { append("bip-0039/english.txt") }
                append(", 2048 words, sha256 ")
                withStyle(code) { append(sha.take(8) + "…") }
                append(". $links undirected links, $perWord per word. Semantic index CC BY-SA 4.0 after ConceptNet.")
            },
            Modifier.padding(top = 6.dp), fontSize = 11.7.sp, color = p.muted,
        )
    }
}
