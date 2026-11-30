package io.github.chinmay28.bip39explorer.core

import kotlin.math.abs
import kotlin.math.min

/**
 * Finding a word by how it is spelled or said — a port of
 * apps/web/src/lib/letters.ts, with its tests ported as LettersTest.
 *
 * Deliberately not precomputed: a pass over 2048 short strings is well under
 * a millisecond. This is a different kind of knowing from the semantic graph,
 * and the screens keep the two visibly apart: the graph says what a word
 * *means*, this says what it *looks and sounds like*.
 */
data class Hit(
    val word: String,
    /** Why it matched, in the words the screen shows. */
    val why: String,
    /** Lower is a stronger claim. */
    val rank: Double,
)

data class LetterGroup(val kind: String, val words: List<String>)

object Letters {
    /** Consonants folded into classes, every vowel into "A". */
    private val CLASS = mapOf(
        'a' to "A", 'e' to "A", 'i' to "A", 'o' to "A", 'u' to "A", 'y' to "A",
        'b' to "B", 'p' to "B", 'f' to "F", 'v' to "F", 'd' to "D", 't' to "D",
        'g' to "K", 'k' to "K", 'c' to "K", 'q' to "K", 'j' to "J",
        's' to "S", 'z' to "S", 'x' to "S", 'm' to "N", 'n' to "N",
        'l' to "L", 'r' to "R", 'w' to "W", 'h' to "",
    )

    private val REWRITES = listOf(
        Regex("^gh") to "g",
        Regex("gh") to "",
        Regex("ph") to "f",
        Regex("ck") to "k",
        Regex("c(?=[eiy])") to "s",
        Regex("^kn") to "n",
        Regex("^wr") to "r",
        Regex("mb$") to "m",
    )
    private val FINAL_E = Regex("e$")
    private val DOUBLES = Regex("(.)\\1+")
    private val NOT_LETTER = Regex("[^a-z]")

    fun soundKey(word: String): String {
        var s = word
        // The JS applies each rewrite once, in order; the first two are
        // anchored, so "^gh" then "gh" (global) is what it says.
        s = s.replaceFirst(REWRITES[0].first, REWRITES[0].second)
        for ((pattern, with) in REWRITES.drop(1)) s = s.replace(pattern, with)
        if (s.length > 3) s = s.replaceFirst(FINAL_E, "")
        s = s.replace(DOUBLES, "$1")

        val out = StringBuilder()
        for (ch in s) {
            val c = CLASS[ch]
            if (!c.isNullOrEmpty() && (out.isEmpty() || out.last().toString() != c)) out.append(c)
        }
        return out.toString()
    }

    /** Damerau–Levenshtein distance with an early cutoff: cap + 1 once the budget is spent. */
    fun editDistance(a: String, b: String, cap: Int): Int {
        val m = a.length
        val n = b.length
        if (abs(m - n) > cap) return cap + 1

        var previous2 = IntArray(0)
        var previous = IntArray(n + 1) { it }
        var current = IntArray(n + 1)
        for (i in 1..m) {
            current[0] = i
            var best = i
            for (j in 1..n) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = min(min(previous[j] + 1, current[j - 1] + 1), previous[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    v = min(v, previous2[j - 2] + 1)
                }
                current[j] = v
                if (v < best) best = v
            }
            if (best > cap) return cap + 1
            previous2 = previous
            previous = current.copyOf()
        }
        return previous[n]
    }

    /** Do the query's letters appear in this word, in order, gaps allowed? */
    fun isSubsequence(query: String, word: String): Boolean {
        if (query.isEmpty()) return true
        var i = 0
        for (ch in word) {
            if (ch == query[i]) i++
            if (i == query.length) return true
        }
        return false
    }

    fun normalise(raw: String): String = raw.lowercase().replace(NOT_LETTER, "")

    fun buildSoundGroups(words: List<String>): Map<String, List<String>> {
        val groups = LinkedHashMap<String, MutableList<String>>()
        for (word in words) groups.getOrPut(soundKey(word)) { ArrayList() }.add(word)
        return groups
    }

    /**
     * A ladder of match reasons, strongest rung first, each word reported
     * once under the best reason that found it.
     */
    fun search(words: List<String>, soundGroups: Map<String, List<String>>, rawQuery: String): List<Hit> {
        val q = normalise(rawQuery)
        if (q.isEmpty()) return emptyList()

        val seen = LinkedHashMap<String, Hit>()
        fun add(word: String, why: String, rank: Double) {
            if (word !in seen) seen[word] = Hit(word, why, rank)
        }

        for (word in words) {
            if (word == q) add(word, "exact", 0.0)
            else if (word.startsWith(q)) add(word, "starts with", 1 + (word.length - q.length) / 64.0)
        }
        for (word in words) {
            if (word !in seen && word.contains(q)) add(word, "contains", 3.0)
        }
        if (q.length >= 3) {
            // One slip is plenty of licence on a short query; on a long one, two.
            val cap = if (q.length <= 4) 1 else 2
            for (word in words) {
                if (word in seen) continue
                val d = editDistance(q, word, cap)
                if (d <= cap) add(word, "$d edit${if (d == 1) "" else "s"} away", 2.0 + (d - 1))
            }
        }
        for (word in soundGroups[soundKey(q)].orEmpty()) add(word, "sounds like", 3.5)
        if (q.length >= 3) {
            for (word in words) {
                if (word !in seen && isSubsequence(q, word)) add(word, "letters in order", 4.0)
            }
        }
        return seen.values.sortedWith(compareBy<Hit> { it.rank }.thenBy { it.word })
    }

    /** The look-and-sound neighbourhood of one word, for the strip under the map. */
    fun neighbours(words: List<String>, soundGroups: Map<String, List<String>>, word: String): List<LetterGroup> {
        val groups = listOf(
            LetterGroup("same first letters", words.filter { it != word && it.startsWith(word.take(3)) }),
            LetterGroup("sounds like", soundGroups[soundKey(word)].orEmpty().filter { it != word }),
            LetterGroup("one edit away", words.filter { it != word && editDistance(word, it, 1) <= 1 }),
            LetterGroup(
                "rhymes with",
                if (word.length >= 4) words.filter { it != word && it.length >= 4 && it.takeLast(3) == word.takeLast(3) } else emptyList(),
            ),
        )
        return groups.filter { it.words.isNotEmpty() }
    }
}
