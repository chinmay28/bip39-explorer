package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * apps/web/src/lib/graph.test.ts, case for case, on its ten-word fixture.
 *
 *   bird ──has-part──> wing
 *   bird <──is-a────── eagle, hen
 *   bird ──at────────> nest
 *   eagle ~~~~~~~~~~~~ hawk, raven      (associated)
 *   hen ~~~~~~~~~~~~~~ egg
 *   bolt sits off to one side, joined to nothing.
 */
class GraphTest {
    private fun word(w: String, vararg n: Neighbour) = WordEntry(w = w, n = n.toList())
    private fun n(to: Int, relation: String, score: Int, mask: Int) = Neighbour(to, relation, score, mask)

    private val fixture = listOf(
        /* 0 */ word("bird", n(1, "has-part", 90, 1), n(2, "kind", 88, 1), n(3, "kind", 80, 1), n(4, "at", 70, 2)),
        /* 1 */ word("wing", n(5, "is-a", 60, 1)),
        /* 2 */ word("eagle", n(0, "is-a", 88, 1), n(6, "associated", 70, 4), n(7, "associated", 50, 4)),
        /* 3 */ word("hen", n(8, "has-part", 65, 2)),
        /* 4 */ word("nest"),
        /* 5 */ word("limb"),
        /* 6 */ word("hawk", n(7, "associated", 45, 4)),
        /* 7 */ word("raven"),
        /* 8 */ word("egg"),
        /* 9 */ word("bolt"),
    )
    private val graph = Graphs.build(fixture)
    private fun nameOf(i: Int) = fixture[i].w

    // buildGraph

    @Test fun makesEveryEdgeCrossableInBothDirections() {
        assertTrue("bird" in graph[1].map { nameOf(it.to) })
        assertTrue("bird" in graph[4].map { nameOf(it.to) })
    }

    @Test fun flipsTheLabelWhenItInfersTheReverseDirection() {
        val back = graph[1].find { it.to == 0 }
        assertEquals("part-of", back?.relation)
        assertEquals(false, back?.stated)
    }

    @Test fun prefersADirectionTheIndexActuallyStates() {
        val stated = graph[2].find { it.to == 0 }
        assertEquals("is-a", stated?.relation)
        assertEquals(true, stated?.stated)
    }

    @Test fun ranksEachWordsEdgesStrongestFirst() {
        val scores = graph[0].map { it.score }
        assertEquals(scores.sortedDescending(), scores)
    }

    @Test fun leavesAnUnconnectedWordWithNoEdges() {
        assertEquals(0, graph[9].size)
    }

    // strongNeighbours and coherence

    @Test fun countsOnlyLinksWorthCallingARelation() {
        assertEquals(4, Graphs.strongNeighbours(graph, 0).size)
    }

    @Test fun scoresACandidateThatSharesTheRootsCompanyAboveOneThatDoesNot() {
        val root = Graphs.strongNeighbours(graph, 0)
        assertTrue(Graphs.coherence(graph, 6, root) > Graphs.coherence(graph, 9, root))
    }

    // childrenOf

    @Test fun neverWalksBackToAnAncestor() {
        val kids = Graphs.childrenOf(graph, 2, 1, setOf(0, 2), null)
        assertFalse(0 in kids.map { it.to })
    }

    @Test fun leavesTheFirstTwoLevelsRankedByRawStrength() {
        val kids = Graphs.childrenOf(graph, 0, 0, setOf(0), Graphs.strongNeighbours(graph, 0))
        assertEquals(listOf("wing", "eagle", "hen", "nest"), kids.map { nameOf(it.to) })
    }

    @Test fun keepsAWeakStragglerOutOfTheStrongNeighbourSet() {
        assertTrue(7 in Graphs.strongNeighbours(graph, 6))
    }

    @Test fun prefersOnTopicCandidatesFromTheThirdLevelDown() {
        val root = Graphs.strongNeighbours(graph, 0)
        val ancestors = setOf(0, 2, 6)
        val drifting = Graphs.childrenOf(graph, 6, 2, ancestors, null).map { it.to }
        val focused = Graphs.childrenOf(graph, 6, 2, ancestors, root).map { it.to }
        assertTrue(7 in drifting)
        assertTrue(7 in focused)
        assertEquals(drifting.toSet(), focused.toSet())
    }

    @Test fun honoursThePerLevelBudget() {
        assertEquals(3, Graphs.childrenOf(graph, 0, 3, setOf(0), null).size)
    }

    // strongestPath

    @Test fun findsAChainAndReportsTheRelationOfEachLink() {
        val chain = Graphs.strongestPath(graph, 1, 8)
        assertNotNull(chain)
        assertEquals(listOf("bird", "hen", "egg"), chain!!.map { nameOf(it.word) })
        assertEquals("part-of", chain[0].edge.relation)
    }

    @Test fun returnsAnEmptyChainForAWordAndItself() {
        assertEquals(emptyList<PathStep>(), Graphs.strongestPath(graph, 3, 3))
    }

    @Test fun returnsNullWhenNothingConnectsTheTwo() {
        assertNull(Graphs.strongestPath(graph, 0, 9))
    }

    @Test fun prefersALongerChainOfStrongLinksToAShortWeakOne() {
        val withShortcut = Graphs.build(
            fixture.mapIndexed { i, e -> if (i == 0) e.copy(n = e.n + n(7, "associated", 4, 4)) else e },
        )
        val chain = Graphs.strongestPath(withShortcut, 0, 7)!!
        assertEquals(2, chain.size)
        assertEquals("eagle", nameOf(chain[0].word))
    }

    // twoStepsOut

    @Test fun suggestsWordsReachedThroughSharedCompanyNeverDirectNeighbours() {
        val suggestions = Graphs.twoStepsOut(graph, 0).map(::nameOf)
        assertFalse("wing" in suggestions)
        assertFalse("bird" in suggestions)
        assertTrue(suggestions.containsAll(listOf("hawk", "egg", "limb")))
    }

    @Test fun saysNothingForAWordWithNothingAroundIt() {
        assertEquals(emptyList<Int>(), Graphs.twoStepsOut(graph, 9))
    }

    // groupsFor

    @Test fun bundlesNeighboursByRelationStrongestRelationFirst() {
        val groups = Graphs.groupsFor(graph, 0, 4) { 0 }
        assertEquals("has-part", groups[0].relation)
        assertEquals(2, groups.find { it.relation == "kind" }?.edges?.size)
    }

    @Test fun capsWhatItShowsWithoutLosingTheCount() {
        val kinds = Graphs.groupsFor(graph, 0, 1) { 0 }.first { it.relation == "kind" }
        assertEquals(1, kinds.shown.size)
        assertEquals(2, kinds.edges.size)
    }

    // The tree's rows, on the same fixture (Tree.tsx's buildRows/keysToDepth).

    @Test fun keysToDepthOpensExactlyTheLevelsAsked() {
        val keys = Tree.keysToDepth(graph, 0, 2, true)
        assertTrue("/0" in keys)
        assertTrue("/0/1" in keys)
        assertFalse(keys.any { it.count { c -> c == '/' } > 2 })
    }

    @Test fun treeRowsWalkOutwardWithoutRevisitingAnAncestor() {
        val rows = Tree.rows(graph, 0, Tree.keysToDepth(graph, 0, 4, true), true).rows
        assertEquals(0, rows[0].index)
        assertNull(rows[0].edge)
        for (row in rows) {
            val path = row.key.split('/').filter { it.isNotEmpty() }.map(String::toInt)
            assertEquals(path.size, path.toSet().size)
        }
        // bird's children come first, strongest first, as in the map.
        assertEquals(listOf(1, 5), rows.drop(1).take(2).map { it.index })
    }
}
