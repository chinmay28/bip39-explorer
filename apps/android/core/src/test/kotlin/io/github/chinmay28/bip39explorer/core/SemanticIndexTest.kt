package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** The committed index, read the way the app reads its asset. */
class SemanticIndexTest {
    private val index = Repo.INDEX

    @Test fun isIndexAlignedToTheWordlist() {
        assertEquals(Repo.WORDS, index.words)
        assertEquals(2048, index.words.size)
        assertEquals(64, index.sha256.length)
    }

    @Test fun topicsAgreeWithThemselves() {
        // The mismatch tools/check_index.py once caught, checked again here.
        for (topic in index.topics) assertEquals(topic.label, topic.size, topic.members.size)
    }

    @Test fun everyRelationHasAFamilyAndALabel() {
        val used = index.entries.flatMap { e -> e.n.map { it.relation } }.toSet()
        for (relation in used) {
            assertTrue(relation, relation in index.relations)
            Relations.familyOf(relation)
        }
    }

    @Test fun theRealGraphMirrorsEveryEdge() {
        val graph = Graphs.build(index.entries)
        for ((from, list) in graph.withIndex()) {
            for (edge in list) assertTrue(graph[edge.to].any { it.to == from })
        }
        assertTrue(Graphs.linkCount(graph) > 10_000)
    }

    @Test fun readsAWordsFacts() {
        val abandon = index.entries[0]
        assertEquals("abandon", abandon.w)
        assertEquals("v", abandon.pos)
        assertTrue(abandon.gloss!!.isNotEmpty())
        assertEquals("means the same", index.relationLabel("synonym"))
        assertEquals(99, index.relationRank("no-such-relation"))
        assertEquals("all three sources", SemanticIndex.sourceName(7))
    }

    @Test fun jsonReadsEscapesAndRejectsGarbage() {
        @Suppress("UNCHECKED_CAST")
        val m = Json.parse("""{"a":"x\"é\n","b":[1,-2.5e1,true,null],"c":{}}""") as Map<String, Any?>
        assertEquals("x\"é\n", m["a"])
        assertEquals(listOf(1.0, -25.0, true, null), m["b"])
        assertEquals(emptyMap<String, Any?>(), m["c"])
        assertNull(Json.parse("null"))
        for (bad in listOf("", "{", "[1,]", "{\"a\" 1}", "tru", "1 2")) {
            try {
                Json.parse(bad)
                fail("parsed $bad")
            } catch (_: IllegalArgumentException) {
            }
        }
        assertFalse(Json.parse("false") as Boolean)
    }
}
