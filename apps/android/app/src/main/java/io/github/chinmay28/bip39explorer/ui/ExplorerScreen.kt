package io.github.chinmay28.bip39explorer.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.ExplorerData
import io.github.chinmay28.bip39explorer.R
import io.github.chinmay28.bip39explorer.core.Letters
import io.github.chinmay28.bip39explorer.core.Tree
import kotlinx.coroutines.launch

/** The three views, as the web's tab bar names them. */
enum class ExplorerView(val label: String, val icon: ImageVector) {
    MAP("Map", Glyphs.Map),
    TREE("Tree", Glyphs.Tree),
    PATH("Path", Glyphs.Path),
}

private const val TRAIL_LIMIT = 12

/** Saveable as a plain string, so state survives a theme switch without a Parcelable in sight. */
private fun <T> asString(encode: (T) -> String, decode: (String) -> T) =
    Saver<MutableState<T>, String>(save = { encode(it.value) }, restore = { mutableStateOf(decode(it)) })

private val intList = asString<List<Int>>({ it.joinToString(",") }, { s -> s.split(',').filter(String::isNotEmpty).map(String::toInt) })
private val intSet = asString<Set<Int>>({ it.joinToString(",") }, { s -> s.split(',').filter(String::isNotEmpty).map(String::toInt).toSet() })
private val keySet = asString<Set<String>>({ it.joinToString("|") }, { s -> s.split('|').filter(String::isNotEmpty).toSet() })

/**
 * The native explorer: apps/web/src/app/App.tsx as a phone screen. The same
 * state, honestly small — where you are, how you got here, which view, what
 * is unfolded — and everything else derived through :core.
 *
 * Meaning (the map, tree, path and card, from the committed graph) and
 * spelling and sound (the search ladder and the letters strip, computed live)
 * stay visibly apart, as on the page.
 */
@Composable
fun ExplorerScreen(
    data: ExplorerData,
    version: String,
    modeLine: String,
    serverLabel: String,
    onOpenServer: () -> Unit,
    onAbout: () -> Unit,
) {
    val p = LocalPalette.current
    val narrow = LocalConfiguration.current.screenWidthDp < 700
    val start = data.index.at["bird"] ?: 0

    var word by rememberSaveable { mutableStateOf(start) }
    // A phone opens on Tree: the map wants width, the tree wants a column.
    var view by rememberSaveable { mutableStateOf(if (narrow) ExplorerView.TREE else ExplorerView.MAP) }
    var trail by rememberSaveable(saver = intList) { mutableStateOf(listOf(start)) }
    var query by rememberSaveable { mutableStateOf("") }
    var opened by rememberSaveable(saver = intSet) { mutableStateOf(emptySet()) }
    var depth by rememberSaveable { mutableStateOf(2) }
    var coherent by rememberSaveable { mutableStateOf(true) }
    var unfolded by rememberSaveable(saver = keySet) { mutableStateOf(Tree.keysToDepth(data.graph, start, 2, true)) }
    var draft by rememberSaveable { mutableStateOf("") }
    var target by rememberSaveable { mutableStateOf("") }
    var flashing by rememberSaveable { mutableStateOf(false) }

    val hits = remember(query) { Letters.search(data.words, data.soundGroups, query) }
    val letters = remember(word) { Letters.neighbours(data.words, data.soundGroups, data.words[word]) }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()

    /** Moving to a word resets what was opened around the previous one. */
    fun goTo(next: Int, fromTrail: Boolean = false) {
        if (next == word || next < 0) return
        word = next
        opened = emptySet()
        unfolded = Tree.keysToDepth(data.graph, next, depth, coherent)
        if (!fromTrail) trail = (trail + next).takeLast(TRAIL_LIMIT)
        // The view is the third item; bring it into sight, as the page does by
        // having it right under the search.
        scope.launch { if (list.firstVisibleItemIndex > 2) list.animateScrollToItem(2) }
    }

    fun goToWord(name: String) {
        data.index.at[name]?.let { goTo(it) }
    }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize().then(if (flashing) Modifier.blur(14.dp) else Modifier)) {
            Header(version, modeLine, serverLabel, onOpenServer, onAbout, onBadge = { flashing = true })
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().imePadding(),
                state = list,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Column(Modifier.widthIn(max = 1180.dp).padding(horizontal = 14.dp)) {
                        SearchBlock(
                            query = query,
                            hits = hits,
                            limit = if (narrow) 12 else 20,
                            onQuery = { query = it },
                            onSelect = ::goToWord,
                            onSubmit = { hits.firstOrNull()?.let { goToWord(it.word) } },
                        )
                    }
                }
                item {
                    Column(Modifier.widthIn(max = 1180.dp).padding(horizontal = 14.dp)) {
                        TrailRow(trail, data.words) { position ->
                            val dest = trail[position]
                            trail = trail.take(position + 1)
                            if (dest != word) goTo(dest, fromTrail = true)
                        }
                    }
                }
                item {
                    Column(Modifier.widthIn(max = 1180.dp).padding(start = 14.dp, end = 14.dp, top = 11.dp)) {
                        when (view) {
                            ExplorerView.MAP -> MapView(
                                data, word, narrow, opened, coherent,
                                onSelect = { goTo(it) },
                                onToggleOpen = { i -> opened = if (i in opened) opened - i else opened + i },
                            )
                            ExplorerView.TREE -> TreeView(
                                data, word, depth, coherent, unfolded,
                                onSelect = { goTo(it) },
                                onToggleFold = { k -> unfolded = if (k in unfolded) unfolded - k else unfolded + k },
                                onSetDepth = { d ->
                                    depth = d
                                    unfolded = Tree.keysToDepth(data.graph, word, d, coherent)
                                },
                                onToggleCoherent = {
                                    coherent = !coherent
                                    unfolded = Tree.keysToDepth(data.graph, word, depth, coherent)
                                },
                            )
                            ExplorerView.PATH -> PathView(
                                data, word, draft, target,
                                onDraft = { draft = it },
                                onTarget = { target = it },
                                onSelect = { goTo(it) },
                            )
                        }
                    }
                }
                item {
                    Column(Modifier.widthIn(max = 1180.dp).padding(horizontal = 14.dp)) {
                        WordCard(data, word) { goTo(it) }
                        LettersBlock(letters, ::goToWord)
                        Legend()
                        Footnote(data.index.sha256, data.linkCount, data.linksPerWord)
                        Box(Modifier.height(24.dp))
                    }
                }
            }
            TabBar(view) { view = it }
        }
        if (flashing) DevFlashOverlay(onDone = { flashing = false })
    }
}

/**
 * `.app__header`: the mark, the name in monospace with the version and the
 * mode under it, then "Open my server", About and the developer badge.
 */
@Composable
private fun Header(
    version: String,
    modeLine: String,
    serverLabel: String,
    onOpenServer: () -> Unit,
    onAbout: () -> Unit,
    onBadge: () -> Unit,
) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.bg).windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painterResource(R.drawable.bip_logo), contentDescription = null,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(5.dp)),
            )
            Column(Modifier.padding(start = 7.dp).weight(1f)) {
                Text("bip39 explorer", fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.text, maxLines = 1)
                Text("$version · $modeLine", fontFamily = Mono, fontSize = 10.sp, letterSpacing = 0.5.sp, color = p.muted, maxLines = 1)
            }
            IconButton(onClick = onOpenServer) {
                Icon(Glyphs.Server, contentDescription = serverLabel, tint = p.muted, modifier = Modifier.size(21.dp))
            }
            IconButton(onClick = onAbout) {
                Icon(Glyphs.About, contentDescription = "About this app", tint = p.muted, modifier = Modifier.size(21.dp))
            }
            Box(Modifier.width(1.dp).height(28.dp).background(p.border))
            DevBadge(onClick = onBadge, modifier = Modifier.padding(start = 4.dp))
        }
        Text(
            "No network calls, ever. Never type a real seed phrase.",
            Modifier.padding(horizontal = 14.dp).padding(bottom = 6.dp), fontSize = 10.5.sp, color = p.muted,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
    }
}

/** `.tab-bar`: CountRoster's, three views, the current one in the primary colour. */
@Composable
private fun TabBar(view: ExplorerView, onView: (ExplorerView) -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.surface).windowInsetsPadding(WindowInsets.navigationBars)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
        Row(Modifier.fillMaxWidth().height(58.dp)) {
            for (item in ExplorerView.entries) {
                val current = item == view
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .semantics { selected = current }
                        .clickable { onView(item) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(item.icon, contentDescription = null, tint = if (current) p.primary else p.muted, modifier = Modifier.size(21.dp))
                    Text(
                        item.label, fontSize = 11.sp, color = if (current) p.primary else p.muted,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}
