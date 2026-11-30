package io.github.chinmay28.bip39explorer.core

import java.util.PriorityQueue
import kotlin.math.ln
import kotlin.math.min

/**
 * Everything the explorer works out for itself from the committed graph — a
 * port of apps/web/src/lib/graph.ts, rule for rule, with its tests ported
 * case for case (GraphTest, on the same ten-word fixture). Same inputs, same
 * answers: the phone and the page must never disagree about what a word is
 * linked to.
 *
 * Pure, and takes its graph as an argument.
 */
class Edge internal constructor(
    /** Index of the word at the far end. */
    val to: Int,
    relation: String,
    score: Int,
    mask: Int,
    stated: Boolean,
) {
    var relation: String = relation
        private set

    /** 0-100. */
    var score: Int = score
        private set

    /** Bitfield: 1 WordNet, 2 ConceptNet, 4 Numberbatch. */
    var mask: Int = mask
        private set

    /** False when this direction was inferred by inverting a stated edge. */
    var stated: Boolean = stated
        private set

    internal fun merge(relation: String, score: Int, mask: Int, stated: Boolean) {
        if (stated && !this.stated) {
            this.relation = relation
            this.stated = true
        }
        if (score > this.score) this.score = score
        this.mask = this.mask or mask
    }

    override fun toString() = "Edge(to=$to, $relation, $score, mask=$mask, stated=$stated)"
}

typealias Graph = List<List<Edge>>

data class PathStep(val word: Int, val edge: Edge)

data class RelationGroup(val relation: String, val best: Int, val edges: List<Edge>, val shown: List<Edge>)

object Graphs {
    /** An edge weaker than this is a hint, not a claim about the subject. */
    const val STRONG = 30

    /** How many children each tree level is allowed. */
    val PER_LEVEL = listOf(6, 4, 3, 3, 2)

    /**
     * Merge the directed index into an undirected graph: every edge mirrored,
     * reverse-only edges relabelled by their inverse, and a direction the
     * index actually states always winning over one inferred backwards.
     */
    fun build(entries: List<WordEntry>): Graph {
        val graph = List(entries.size) { ArrayList<Edge>() }
        val seen = HashMap<Long, Edge>()
        val width = entries.size.toLong()

        fun put(from: Int, to: Int, relation: String, score: Int, mask: Int, stated: Boolean) {
            val key = from * width + to
            val existing = seen[key]
            if (existing != null) {
                existing.merge(relation, score, mask, stated)
                return
            }
            val edge = Edge(to, relation, score, mask, stated)
            seen[key] = edge
            graph[from].add(edge)
        }

        entries.forEachIndexed { from, entry ->
            for (row in entry.n) {
                put(from, row.to, row.relation, row.score, row.mask, true)
                put(row.to, from, Relations.INVERSE[row.relation] ?: row.relation, row.score, row.mask, false)
            }
        }
        for (list in graph) list.sortWith(compareByDescending<Edge> { it.score }.thenBy { it.to })
        return graph
    }

    fun strongNeighbours(graph: Graph, index: Int): Set<Int> {
        val set = LinkedHashSet<Int>()
        for (edge in graph[index]) if (edge.score >= STRONG) set.add(edge.to)
        return set
    }

    /**
     * How much a candidate still belongs to the world of the word we set out
     * from, measured as strong neighbours shared with it. Without this, every
     * hop optimises locally and a branch drifts off the subject.
     */
    fun coherence(graph: Graph, candidate: Int, rootSet: Set<Int>): Double {
        var shared = 0
        for (edge in graph[candidate]) if (edge.to in rootSet) shared++
        return 1 + (0.5 * min(shared, 6)) / 6
    }

    /**
     * The children of a node in the tree. Ancestors are dropped; from the
     * third level down candidates are re-ranked by coherence with the root,
     * the first two levels are reported honestly, strongest first.
     */
    fun childrenOf(graph: Graph, index: Int, depth: Int, ancestors: Set<Int>, rootSet: Set<Int>?): List<Edge> {
        val limit = PER_LEVEL[min(depth, PER_LEVEL.size - 1)]
        val candidates = graph[index].filter { it.to !in ancestors }
        if (depth < 2 || rootSet == null) return candidates.take(limit)
        return candidates
            .map { it to (it.score / 100.0) * coherence(graph, it.to, rootSet) }
            .sortedWith(compareByDescending<Pair<Edge, Double>> { it.second }.thenBy { it.first.to })
            .take(limit)
            .map { it.first }
    }

    /**
     * The strongest chain of relations joining two words: Dijkstra over
     * −log(score), so a route costs the product of its links rather than
     * their count. Null when no chain exists, empty when the words are one.
     */
    fun strongestPath(graph: Graph, from: Int, to: Int): List<PathStep>? {
        if (from == to) return emptyList()
        val size = graph.size
        val cost = DoubleArray(size) { Double.POSITIVE_INFINITY }
        val via = IntArray(size) { -1 }
        val viaEdge = arrayOfNulls<Edge>(size)
        val settled = BooleanArray(size)
        cost[from] = 0.0

        val heap = PriorityQueue<Pair<Double, Int>>(compareBy<Pair<Double, Int>> { it.first })
        heap.add(0.0 to from)
        while (heap.isNotEmpty()) {
            val (distance, node) = heap.poll()
            if (settled[node]) continue
            settled[node] = true
            if (node == to) break
            for (edge in graph[node]) {
                val next = distance - ln(edge.score / 100.0)
                if (next < cost[edge.to]) {
                    cost[edge.to] = next
                    via[edge.to] = node
                    viaEdge[edge.to] = edge
                    heap.add(next to edge.to)
                }
            }
        }
        if (cost[to].isInfinite()) return null

        val chain = ArrayList<PathStep>()
        var node = to
        while (node != from) {
            chain.add(PathStep(node, viaEdge[node]!!))
            node = via[node]
        }
        return chain.reversed()
    }

    /**
     * Words two steps out: strongly tied to several of this word's neighbours
     * without being tied to the word itself. Scores multiply along each
     * two-hop route and sum across routes.
     */
    fun twoStepsOut(graph: Graph, index: Int, limit: Int = 6): List<Int> {
        val direct = HashSet<Int>().apply { add(index) }
        for (edge in graph[index]) direct.add(edge.to)

        val totals = LinkedHashMap<Int, Double>()
        for (first in graph[index]) {
            if (first.score < STRONG) continue
            for (second in graph[first.to]) {
                if (second.to in direct || second.score < STRONG) continue
                val gain = (first.score / 100.0) * (second.score / 100.0)
                totals[second.to] = (totals[second.to] ?: 0.0) + gain
            }
        }
        return totals.entries
            .filter { it.value >= 0.5 }
            .sortedWith(compareByDescending<Map.Entry<Int, Double>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key }
    }

    /** A word's neighbours bundled by relation, strongest relation first. */
    fun groupsFor(graph: Graph, index: Int, perGroup: Int, rank: (String) -> Int): List<RelationGroup> {
        val byRelation = LinkedHashMap<String, MutableList<Edge>>()
        for (edge in graph[index]) byRelation.getOrPut(edge.relation) { ArrayList() }.add(edge)
        return byRelation.entries
            .map { (relation, edges) -> RelationGroup(relation, edges[0].score, edges, edges.take(perGroup)) }
            .sortedWith(compareByDescending<RelationGroup> { it.best }.thenBy { rank(it.relation) })
    }

    /** Undirected links in the graph (each mirrored pair counted once). */
    fun linkCount(graph: Graph): Int = graph.sumOf { it.size } / 2
}
