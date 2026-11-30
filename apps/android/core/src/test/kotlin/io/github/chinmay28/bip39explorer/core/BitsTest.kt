package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BitsTest {
    @Test fun elevenBitsInGroupsOfFourFourThree() {
        assertEquals("0000 0000 000", Bits.toBits(0))
        assertEquals("1111 1111 111", Bits.toBits(2047))
        assertEquals("0000 0001 010", Bits.toBits(10))
    }

    @Test fun hexIsPaddedAndUpperCase() {
        assertEquals("0x000", Bits.toHex(0))
        assertEquals("0x0AB", Bits.toHex(171))
        assertEquals("0x7FF", Bits.toHex(2047))
    }

    @Test fun indexAndPartOfSpeech() {
        assertEquals("0042", Bits.padIndex(42))
        assertEquals("adjective", Bits.partOfSpeech("s"))
        assertEquals("x", Bits.partOfSpeech("x"))
        assertNull(Bits.partOfSpeech(null))
    }
}
