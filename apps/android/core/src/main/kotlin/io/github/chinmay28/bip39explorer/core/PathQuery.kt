package io.github.chinmay28.bip39explorer.core

/**
 * What the Path view says for a second word — the result logic of
 * apps/web/src/components/PathFinder.tsx.
 */
sealed interface PathResult {
    data object Idle : PathResult
    data class Unknown(val typed: String, val nearest: String?) : PathResult
    data object Same : PathResult
    data class Unreachable(val typed: String) : PathResult
    data class Chain(val steps: List<PathStep>, val strength: Double) : PathResult
}

object PathQuery {
    fun resolve(
        graph: Graph,
        words: List<String>,
        at: Map<String, Int>,
        soundGroups: Map<String, List<String>>,
        from: Int,
        rawTarget: String,
    ): PathResult {
        val typed = Letters.normalise(rawTarget)
        if (typed.isEmpty()) return PathResult.Idle
        val to = at[typed] ?: return PathResult.Unknown(typed, Letters.search(words, soundGroups, typed).firstOrNull()?.word)
        if (to == from) return PathResult.Same
        val chain = Graphs.strongestPath(graph, from, to) ?: return PathResult.Unreachable(typed)
        val strength = chain.fold(1.0) { total, step -> total * (step.edge.score / 100.0) }
        return PathResult.Chain(chain, strength)
    }

    /** The "Try …" word offered before anything is typed. */
    fun suggestion(words: List<String>, from: Int): String = words[((from.toLong() * 7919 + 101) % words.size).toInt()]
}
