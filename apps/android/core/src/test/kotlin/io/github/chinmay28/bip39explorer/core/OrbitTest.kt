package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The map's layout over the real index, and the Path view's answers. */
class OrbitTest {
    private val index = Repo.INDEX
    private val graph = Graphs.build(index.entries)
    private val bird = index.at.getValue("bird")

    @Test fun aPhoneGetsFourSpokesAndThreeWordsEach() {
        val scene = Orbit.scene(index, graph, bird, narrow = true, opened = emptySet(), coherent = true)
        assertTrue(scene.shownGroups in 1..4)
        assertEquals(scene.shownGroups, scene.spokes.size)
        assertTrue(scene.pills.size <= 12)
        assertEquals(scene.pills.size, scene.toggles.size)
        assertTrue(scene.viewBox.width >= 340.0)
    }

    @Test fun theSameWordAlwaysDrawsTheSameMap() {
        val a = Orbit.scene(index, graph, bird, true, emptySet(), true)
        val b = Orbit.scene(index, graph, bird, true, emptySet(), true)
        assertEquals(a, b)
    }

    @Test fun openingANodeFansOutUpToThreeChildrenNotAlreadyOnTheMap() {
        val closed = Orbit.scene(index, graph, bird, true, emptySet(), true)
        val first = closed.pills.first().index
        val open = Orbit.scene(index, graph, bird, true, setOf(first), true)
        val kids = open.pills.filter { it.child }
        assertTrue(kids.size in 1..3)
        val onMap = closed.pills.map { it.index }.toSet() + bird
        assertTrue(kids.none { it.index in onMap })
        assertTrue(open.toggles.first { it.index == first }.open)
    }

    @Test fun tapsLandOnWhatIsDrawn() {
        val scene = Orbit.scene(index, graph, bird, true, emptySet(), true)
        val pill = scene.pills.first()
        assertEquals(Orbit.Target.Select(pill.index), scene.hitAt(pill.x, pill.y))
        val toggle = scene.toggles.first()
        assertEquals(Orbit.Target.ToggleOpen(toggle.index), scene.hitAt(toggle.x, toggle.y))
        assertNull(scene.hitAt(0.0, 0.0))
    }

    @Test fun pathFindsAChainOrSaysWhyNot() {
        val sounds = Letters.buildSoundGroups(index.words)
        fun resolve(target: String) = PathQuery.resolve(graph, index.words, index.at, sounds, bird, target)
        assertEquals(PathResult.Idle, resolve(" "))
        assertEquals(PathResult.Same, resolve("Bird"))
        val unknown = resolve("recieve") as PathResult.Unknown
        assertEquals("receive", unknown.nearest)
        val chain = resolve("ocean") as PathResult.Chain
        assertEquals(index.at.getValue("ocean"), chain.steps.last().word)
        assertTrue(chain.strength in 0.0..1.0)
    }
}
