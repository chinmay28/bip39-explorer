package io.github.chinmay28.bip39explorer.core

/**
 * The tree view's rows — buildRows and keysToDepth from
 * apps/web/src/components/Tree.tsx, so the phone unrolls the same branches,
 * in the same order, as the page.
 */
data class TreeRow(
    val index: Int,
    val depth: Int,
    /** Path from the root, so the same word can be open in one branch and shut in another. */
    val key: String,
    val edge: Edge?,
    val open: Boolean,
    val leaf: Boolean,
)

data class TreeRows(val rows: List<TreeRow>, val truncated: Boolean)

object Tree {
    const val MAX_ROWS = 400
    val DEPTHS = listOf(1, 2, 3, 4)

    fun rows(graph: Graph, root: Int, unfolded: Set<String>, coherent: Boolean): TreeRows {
        val rows = ArrayList<TreeRow>()
        val rootSet = if (coherent) Graphs.strongNeighbours(graph, root) else null
        var truncated = false

        fun walk(index: Int, depth: Int, path: String, ancestors: Set<Int>, edge: Edge?) {
            if (rows.size >= MAX_ROWS) {
                truncated = true
                return
            }
            val key = "$path/$index"
            val next = ancestors + index
            val children = Graphs.childrenOf(graph, index, depth, next, rootSet)
            val open = key in unfolded && children.isNotEmpty()
            rows.add(TreeRow(index, depth, key, edge, open, children.isEmpty()))
            if (!open) return
            for (child in children) walk(child.to, depth + 1, key, next, child)
        }

        walk(root, 0, "", emptySet(), null)
        return TreeRows(rows, truncated)
    }

    /** Every branch that should be open to show the tree [depth] levels deep. */
    fun keysToDepth(graph: Graph, root: Int, depth: Int, coherent: Boolean): Set<String> {
        val keys = LinkedHashSet<String>()
        val rootSet = if (coherent) Graphs.strongNeighbours(graph, root) else null

        fun walk(index: Int, level: Int, path: String, ancestors: Set<Int>) {
            if (level >= depth) return
            val key = "$path/$index"
            keys.add(key)
            val next = ancestors + index
            for (edge in Graphs.childrenOf(graph, index, level, next, rootSet)) walk(edge.to, level + 1, key, next)
        }

        walk(root, 0, "", emptySet())
        return keys
    }
}
