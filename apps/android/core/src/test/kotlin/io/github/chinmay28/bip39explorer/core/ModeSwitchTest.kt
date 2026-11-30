package io.github.chinmay28.bip39explorer.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ModeSwitchTest {
    private val url = "http://pi.local:8788/"

    @Test fun aFirstLaunchAsks() {
        assertEquals(ModeAction.Choose(null, askAddress = false), ModeSwitch.onLaunch(ModeState()))
    }

    @Test fun phoneModeOpensTheExplorer() {
        assertEquals(ModeAction.Phone, ModeSwitch.onLaunch(ModeState(AppMode.PHONE, url)))
    }

    @Test fun serverModeOpensTheFirstScreenReadyToGo() {
        assertEquals(ModeAction.Choose(AppMode.SERVER, askAddress = false), ModeSwitch.onLaunch(ModeState(AppMode.SERVER, url)))
        // An address that no longer parses is asked for again.
        assertEquals(ModeAction.Choose(AppMode.SERVER, askAddress = true), ModeSwitch.onLaunch(ModeState(AppMode.SERVER, "not an address")))
    }

    @Test fun openMyServerIsOneTapWithARememberedAddress() {
        assertEquals(ModeAction.Browser(url), ModeSwitch.toServer(ModeState(AppMode.PHONE, url)))
    }

    @Test fun openMyServerAsksOnlyWhenNoAddressIsKnown() {
        assertEquals(ModeAction.Choose(AppMode.SERVER, askAddress = true), ModeSwitch.toServer(ModeState(AppMode.PHONE, null)))
    }

    @Test fun switchingNeverForgetsTheAddress() {
        val server = ModeSwitch.openedServer(ModeState(AppMode.PHONE), url)
        assertEquals(ModeState(AppMode.SERVER, url), server)
        assertEquals(ModeState(AppMode.PHONE, url), ModeSwitch.toPhone(server))
    }

    @Test fun theModeIsAlwaysNamed() {
        assertEquals("on this phone", ModeSwitch.describe(ModeState(AppMode.PHONE, url)))
        assertEquals("server · pi.local:8788", ModeSwitch.describe(ModeState(AppMode.SERVER, url)))
    }
}
