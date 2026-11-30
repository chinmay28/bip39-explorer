package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerAddressTest {
    private fun ok(raw: String) = ServerAddress.parse(raw).getOrThrow()
    private fun bad(raw: String) = assertTrue(raw, ServerAddress.parse(raw).isFailure)

    @Test fun aBareHostIsTheServerOnItsDefaultPort() {
        assertEquals("http://192.168.1.20:8788/", ok("192.168.1.20"))
        assertEquals("http://pi.local:8788/", ok(" Pi.Local "))
        assertEquals("http://pi.local:9000/", ok("pi.local:9000"))
    }

    @Test fun aFullAddressIsKeptAsTyped() {
        assertEquals("https://words.example.com/", ok("https://words.example.com"))
        assertEquals("http://host:8788/explorer/", ok("HTTP://host:8788/explorer/"))
        assertEquals("http://[::1]:8788/", ok("[::1]"))
    }

    @Test fun anythingButAnHttpAddressIsRefused() {
        bad("")
        bad("   ")
        bad("javascript:alert(1)")
        bad("file:///sdcard/x")
        bad("ftp://host/")
        bad("intent://x#Intent;end")
        bad("http://user:pw@host/")
        bad("http://host/#frag")
    }

    @Test fun aRowOfWordsIsNeverAnAddress() {
        bad("abandon ability able about above absent absorb abstract absurd abuse access accident")
        bad("abandon\tability")
        bad("a".repeat(ServerAddress.MAX_LENGTH + 1))
    }
}
