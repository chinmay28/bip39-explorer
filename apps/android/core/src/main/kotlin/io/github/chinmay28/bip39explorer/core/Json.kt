package io.github.chinmay28.bip39explorer.core

/**
 * Just enough JSON to read the committed semantic index, with no dependency.
 *
 * Objects come back as insertion-ordered maps, arrays as lists, numbers as
 * [Double], and `true`/`false`/`null` as themselves. Malformed input throws
 * [IllegalArgumentException] with the offset it gave up at: the index is
 * the app's own asset, so a parse failure is a build mistake to fail loudly
 * on, not a condition to recover from.
 */
object Json {
    fun parse(text: String): Any? {
        val reader = Reader(text)
        reader.space()
        val value = reader.value()
        reader.space()
        if (reader.pos != text.length) reader.fail("trailing data")
        return value
    }

    private class Reader(val s: String) {
        var pos = 0

        fun fail(why: String): Nothing = throw IllegalArgumentException("JSON: $why at offset $pos")

        fun space() {
            while (pos < s.length && s[pos].let { it == ' ' || it == '\n' || it == '\r' || it == '\t' }) pos++
        }

        fun value(): Any? {
            if (pos >= s.length) fail("unexpected end")
            return when (val c = s[pos]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> if (c == '-' || c in '0'..'9') num() else fail("unexpected '$c'")
            }
        }

        private fun literal(word: String, v: Any?): Any? {
            if (!s.startsWith(word, pos)) fail("bad literal")
            pos += word.length
            return v
        }

        private fun obj(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            pos++
            space()
            if (s.getOrNull(pos) == '}') { pos++; return out }
            while (true) {
                space()
                if (s.getOrNull(pos) != '"') fail("expected a key")
                val key = str()
                space()
                if (s.getOrNull(pos) != ':') fail("expected ':'")
                pos++
                space()
                out[key] = value()
                space()
                when (s.getOrNull(pos)) {
                    ',' -> pos++
                    '}' -> { pos++; return out }
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun arr(): List<Any?> {
            val out = ArrayList<Any?>()
            pos++
            space()
            if (s.getOrNull(pos) == ']') { pos++; return out }
            while (true) {
                space()
                out.add(value())
                space()
                when (s.getOrNull(pos)) {
                    ',' -> pos++
                    ']' -> { pos++; return out }
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun str(): String {
            pos++
            val sb = StringBuilder()
            while (true) {
                if (pos >= s.length) fail("unterminated string")
                val c = s[pos++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= s.length) fail("bad escape")
                        when (val e = s[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000c')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > s.length) fail("bad \\u escape")
                                sb.append(s.substring(pos, pos + 4).toIntOrNull(16)?.toChar() ?: fail("bad \\u escape"))
                                pos += 4
                            }
                            else -> fail("bad escape '\\$e'")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun num(): Double {
            val start = pos
            if (s[pos] == '-') pos++
            while (pos < s.length && s[pos].let { it in '0'..'9' || it == '.' || it == 'e' || it == 'E' || it == '+' || it == '-' }) pos++
            return s.substring(start, pos).toDoubleOrNull() ?: fail("bad number")
        }
    }
}
