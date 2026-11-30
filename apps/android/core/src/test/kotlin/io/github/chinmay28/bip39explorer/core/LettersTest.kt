package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** apps/web/src/lib/letters.test.ts, case for case, over the real wordlist. */
class LettersTest {
    private val words = Repo.WORDS
    private val sounds = Letters.buildSoundGroups(words)
    private fun search(q: String) = Letters.search(words, sounds, q)
    private fun hitWords(q: String) = search(q).map { it.word }
    private fun why(q: String, w: String) = search(q).find { it.word == w }?.why

    // soundKey

    @Test fun foldsSpellingsOfTheSameSoundTogether() {
        assertEquals(Letters.soundKey("krane"), Letters.soundKey("crane"))
        assertEquals(Letters.soundKey("gost"), Letters.soundKey("ghost"))
        assertEquals(Letters.soundKey("frut"), Letters.soundKey("fruit"))
    }

    @Test fun keepsAnInitialGhWhichIsNotSilent() {
        assertTrue(Letters.soundKey("ghost").startsWith("K"))
        assertEquals(Letters.soundKey("nite"), Letters.soundKey("night"))
    }

    @Test fun doesNotCollapseWordsThatMerelyRhyme() {
        assertNotEquals(Letters.soundKey("hat"), Letters.soundKey("cat"))
    }

    // editDistance

    @Test fun countsATranspositionAsOneEditNotTwo() {
        assertEquals(1, Letters.editDistance("recieve", "receive", 2))
    }

    @Test fun givesUpOnceTheBudgetIsSpent() {
        assertTrue(Letters.editDistance("abandon", "zoo", 1) > 1)
    }

    @Test fun isZeroForAWordAgainstItself() {
        assertEquals(0, Letters.editDistance("salmon", "salmon", 2))
    }

    // isSubsequence

    @Test fun allowsGapsButNotReordering() {
        assertTrue(Letters.isSubsequence("dscvr", "discover"))
        assertFalse(Letters.isSubsequence("rvcsd", "discover"))
    }

    // searchWords

    @Test fun putsAnExactHitFirst() {
        assertEquals("bird", hitWords("bird")[0])
        assertEquals("exact", why("bird", "bird"))
    }

    @Test fun resolvesTheFourLetterPrefixToExactlyOneWord() {
        val prefixHits = search("sile").filter { it.why == "starts with" || it.why == "exact" }
        assertEquals(listOf("silent"), prefixHits.map { it.word })
    }

    @Test fun catchesATranscriptionSlip() {
        assertTrue("receive" in hitWords("recieve"))
        assertEquals("1 edit away", why("recieve", "receive"))
    }

    @Test fun catchesAWordSpelledByEar() {
        assertEquals("1 edit away", why("krane", "crane"))
        assertTrue("ghost" in hitWords("gost"))
    }

    @Test fun catchesShorthandWithTheLettersInOrder() {
        assertEquals("letters in order", why("dscvr", "discover"))
    }

    @Test fun reportsEachWordOnceUnderItsStrongestReason() {
        val hits = search("sil")
        assertEquals(hits.size, hits.map { it.word }.toSet().size)
    }

    @Test fun ranksStrongerReasonsAheadOfWeakerOnes() {
        val ranks = search("sil").map { it.rank }
        assertEquals(ranks.sorted(), ranks)
    }

    @Test fun ignoresPunctuationAndCaseSoATypedSuffixStillWorks() {
        assertEquals("tion", Letters.normalise("-TION"))
        assertTrue("action" in hitWords("-tion"))
    }

    @Test fun returnsNothingForAnEmptyQueryRatherThanEverything() {
        assertEquals(emptyList<Hit>(), search(""))
        assertEquals(emptyList<Hit>(), search("   "))
    }

    // letterNeighbours

    @Test fun groupsAWordByLookAndSoundDroppingEmptyGroups() {
        val groups = Letters.neighbours(words, sounds, "bird")
        assertTrue("sounds like" in groups.map { it.kind })
        assertTrue(groups.all { it.words.isNotEmpty() })
        assertTrue(groups.none { "bird" in it.words })
    }

    // Beyond the web's cases: the rewrites the ladder depends on.

    @Test fun rewritesDigraphsBeforeFolding() {
        assertEquals(Letters.soundKey("fone"), Letters.soundKey("phone"))
        assertEquals(Letters.soundKey("nock"), Letters.soundKey("knock"))
        assertEquals(Letters.soundKey("rong"), Letters.soundKey("wrong"))
        assertEquals(Letters.soundKey("lam"), Letters.soundKey("lamb"))
        assertEquals(Letters.soundKey("sity"), Letters.soundKey("city"))
    }
}
