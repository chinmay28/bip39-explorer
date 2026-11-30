package io.github.chinmay28.bip39explorer.core

/**
 * A word's position in the list, in the forms BIP-39 cares about —
 * apps/web/src/lib/bits.ts.
 *
 * 2048 = 2^11, so every word carries exactly 11 bits of a seed's entropy.
 * That is the whole of the bits story: per-word index, hex and binary. There
 * is deliberately no phrase-level tooling, because that would mean a field
 * people put real words into.
 */
object Bits {
    fun toBits(index: Int): String {
        val b = Integer.toBinaryString(index).padStart(11, '0')
        return "${b.substring(0, 4)} ${b.substring(4, 8)} ${b.substring(8)}"
    }

    fun toHex(index: Int): String = "0x" + Integer.toHexString(index).uppercase().padStart(3, '0')

    fun padIndex(index: Int): String = index.toString().padStart(4, '0')

    private val PART_OF_SPEECH = mapOf("n" to "noun", "v" to "verb", "a" to "adjective", "s" to "adjective", "r" to "adverb")

    fun partOfSpeech(code: String?): String? = code?.let { PART_OF_SPEECH[it] ?: it }
}
