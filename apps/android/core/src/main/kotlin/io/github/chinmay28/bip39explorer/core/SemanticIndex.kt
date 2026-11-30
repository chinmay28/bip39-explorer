package io.github.chinmay28.bip39explorer.core

/**
 * The committed semantic index (data/semantic-index.json), in the shapes
 * apps/web/src/lib/index-data.ts gives it.
 *
 * The APK carries the file as an asset, byte for byte the one the web bundle
 * inlines, and reads it from inside the app: nothing is fetched.
 */
data class Neighbour(
    /** Index of the neighbouring word. */
    val to: Int,
    val relation: String,
    /** 0-100. */
    val score: Int,
    /** Bitfield: 1 WordNet, 2 ConceptNet, 4 Numberbatch. */
    val mask: Int,
)

data class WordEntry(
    val w: String,
    /** Definition; null for the words with no WordNet entry. */
    val gloss: String? = null,
    /** Part of speech: n, v, a, s, r. */
    val pos: String? = null,
    /** Topic id, null when no community held the word strongly enough. */
    val topic: Int? = null,
    val n: List<Neighbour>,
)

data class Topic(val id: Int, val label: String, val signature: List<String>, val size: Int, val members: List<String>)

data class RelationMeta(val label: String, val rank: Int)

class SemanticIndex(
    val sha256: String,
    val entries: List<WordEntry>,
    val topics: List<Topic>,
    val relations: Map<String, RelationMeta>,
) {
    val words: List<String> = entries.map { it.w }

    /** word -> its position in the BIP-39 list. */
    val at: Map<String, Int> = words.withIndex().associate { (i, w) -> w to i }

    fun relationLabel(relation: String): String = relations[relation]?.label ?: relation

    fun relationRank(relation: String): Int = relations[relation]?.rank ?: 99

    companion object {
        /** Which sources vouched for an edge, from its bitmask. */
        val SOURCE_NAMES = listOf(
            "",
            "WordNet",
            "ConceptNet",
            "WordNet and ConceptNet",
            "Numberbatch",
            "WordNet and Numberbatch",
            "ConceptNet and Numberbatch",
            "all three sources",
        )

        fun sourceName(mask: Int): String = SOURCE_NAMES.getOrNull(mask) ?: "unknown"

        @Suppress("UNCHECKED_CAST")
        fun parse(text: String): SemanticIndex {
            val root = Json.parse(text) as Map<String, Any?>
            require((root["schema"] as Double).toInt() == 1) { "unknown semantic index schema ${root["schema"]}" }
            val wordlist = root["wordlist"] as Map<String, Any?>
            val entries = (root["words"] as List<Map<String, Any?>>).map { e ->
                WordEntry(
                    w = e["w"] as String,
                    gloss = e["g"] as String?,
                    pos = e["p"] as String?,
                    topic = (e["t"] as Double?)?.toInt(),
                    n = (e["n"] as List<List<Any?>>).map { row ->
                        Neighbour(
                            to = (row[0] as Double).toInt(),
                            relation = row[1] as String,
                            score = (row[2] as Double).toInt(),
                            mask = (row[3] as Double).toInt(),
                        )
                    },
                )
            }
            require(entries.size == (wordlist["count"] as Double).toInt()) { "word count does not match the wordlist" }
            val topics = (root["topics"] as List<Map<String, Any?>>).map { t ->
                Topic(
                    id = (t["id"] as Double).toInt(),
                    label = t["label"] as String,
                    signature = t["signature"] as List<String>,
                    size = (t["size"] as Double).toInt(),
                    members = t["members"] as List<String>,
                )
            }
            val relations = (root["relations"] as Map<String, Map<String, Any?>>).mapValues { (_, m) ->
                RelationMeta(m["label"] as String, (m["rank"] as Double).toInt())
            }
            return SemanticIndex(wordlist["sha256"] as String, entries, topics, relations)
        }
    }
}
