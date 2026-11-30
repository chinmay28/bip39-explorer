package io.github.chinmay28.bip39explorer

import android.content.Context
import io.github.chinmay28.bip39explorer.core.Graph
import io.github.chinmay28.bip39explorer.core.Graphs
import io.github.chinmay28.bip39explorer.core.Letters
import io.github.chinmay28.bip39explorer.core.SemanticIndex

/**
 * The committed index, its graph and the sound groups — built once per
 * process from the APK's own asset, as the page builds them once at module
 * scope. Nothing here is fetched or written.
 */
class ExplorerData(val index: SemanticIndex) {
    val words: List<String> get() = index.words
    val graph: Graph = Graphs.build(index.entries)
    val soundGroups: Map<String, List<String>> = Letters.buildSoundGroups(index.words)
    val linkCount: Int = Graphs.linkCount(graph)
    val linksPerWord: String = String.format(java.util.Locale.ROOT, "%.1f", graph.sumOf { it.size }.toDouble() / index.words.size)

    companion object {
        @Volatile private var loaded: ExplorerData? = null

        /** Call off the main thread: the first call parses ~850 kB. */
        fun get(context: Context): ExplorerData =
            loaded ?: synchronized(this) {
                loaded ?: ExplorerData(
                    SemanticIndex.parse(context.assets.open("semantic-index.json").bufferedReader().use { it.readText() }),
                ).also { loaded = it }
            }
    }
}
