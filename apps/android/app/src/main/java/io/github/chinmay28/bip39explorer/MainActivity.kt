package io.github.chinmay28.bip39explorer

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.github.chinmay28.bip39explorer.core.AppMode
import io.github.chinmay28.bip39explorer.core.KeyboardPrivacy
import io.github.chinmay28.bip39explorer.core.ModeAction
import io.github.chinmay28.bip39explorer.core.ModeState
import io.github.chinmay28.bip39explorer.core.ModeSwitch
import io.github.chinmay28.bip39explorer.ui.Bip39Theme
import io.github.chinmay28.bip39explorer.ui.ExplorerScreen
import io.github.chinmay28.bip39explorer.ui.LocalPalette
import io.github.chinmay28.bip39explorer.ui.Mono
import io.github.chinmay28.bip39explorer.ui.PrivateKeyboard
import io.github.chinmay28.bip39explorer.ui.SetupScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The app's one activity: the first screen ("setup") and the native explorer
 * ("explorer"), as two navigation destinations. What goes where is
 * [ModeSwitch]'s decision, in :core; this only carries it out.
 *
 * The app holds no permissions, so "Connect to a server" is an explicit
 * ACTION_VIEW to the phone's browser ([openInBrowser]) and nothing more. The
 * launcher shortcuts arrive here as [ACTION_OPEN_SERVER] and
 * [ACTION_RUN_ON_PHONE].
 *
 * FLAG_SECURE is deliberately not set: everything on screen is the public
 * BIP-39 list and a graph of what its words mean, with nowhere to type a
 * phrase. Blocking screenshots would protect nothing and suggest a secret the
 * design ensures is never there.
 */
class MainActivity : ComponentActivity() {
    private lateinit var store: ModeStore
    private var state by mutableStateOf(ModeState())
    private var nav: NavHostController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // KeyboardPrivacy's constants are Android's; check they still are.
        check(KeyboardPrivacy.IME_FLAG_NO_PERSONALIZED_LEARNING == EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)
        check(KeyboardPrivacy.TYPE_TEXT_FLAG_NO_SUGGESTIONS == InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)
        check(KeyboardPrivacy.TYPE_CLASS_TEXT == InputType.TYPE_CLASS_TEXT && KeyboardPrivacy.TYPE_MASK_CLASS == InputType.TYPE_MASK_CLASS)

        store = ModeStore(this)
        state = store.load()
        val start = if (savedInstanceState == null) startRoute(intent) else routeFor(ModeSwitch.onLaunch(state))

        setContent {
            Bip39Theme {
                PrivateKeyboard {
                    val controller = rememberNavController()
                    nav = controller
                    NavHost(
                        controller,
                        startDestination = start,
                        modifier = Modifier.fillMaxSize().background(LocalPalette.current.bg),
                    ) {
                        // Three faces of the first screen, as plain routes: the
                        // first choice, server mode's own screen, and "which
                        // server?" asked from the explorer (Back returns to it).
                        for (route in listOf(SETUP, SERVER_HOME, ASK_SERVER)) {
                            composable(route) {
                                SetupScreen(
                                    preselect = if (route == SETUP) state.mode else AppMode.SERVER,
                                    rememberedAddress = state.serverAddress,
                                    currentMode = state.mode?.let { ModeSwitch.describe(state) },
                                    version = BuildConfig.VERSION_NAME,
                                    onOpenServer = { address -> openServer(address) },
                                    onRunOnPhone = { runOnPhone() },
                                    onBack = if (route == ASK_SERVER && controller.previousBackStackEntry != null) {
                                        { controller.popBackStack(); Unit }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        composable(EXPLORER) {
                            Explorer(
                                onOpenServer = { act(ModeSwitch.toServer(state)) },
                                onAbout = { startActivity(Intent(this@MainActivity, AboutActivity::class.java)) },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        when (intent.action) {
            ACTION_OPEN_SERVER -> act(ModeSwitch.toServer(state))
            ACTION_RUN_ON_PHONE -> runOnPhone()
        }
    }

    /** The first destination, for a launch or a shortcut. */
    private fun startRoute(intent: Intent?): String = when (intent?.action) {
        ACTION_RUN_ON_PHONE -> {
            save(ModeSwitch.toPhone(state))
            EXPLORER
        }
        ACTION_OPEN_SERVER -> when (val action = ModeSwitch.toServer(state)) {
            is ModeAction.Browser -> {
                save(ModeSwitch.openedServer(state, action.url))
                openInBrowser(action.url)
                serverHome()
            }
            else -> routeFor(action)
        }
        else -> routeFor(ModeSwitch.onLaunch(state))
    }

    private fun routeFor(action: ModeAction): String = when (action) {
        is ModeAction.Choose -> setupRoute(action.preselect, action.askAddress)
        ModeAction.Phone -> EXPLORER
        // A launch never jumps straight out to the browser; the first screen
        // is where server mode starts from.
        is ModeAction.Browser -> serverHome()
    }

    private fun act(action: ModeAction) {
        when (action) {
            is ModeAction.Browser -> openServer(action.url)
            is ModeAction.Choose -> nav?.navigate(setupRoute(action.preselect, action.askAddress))
            ModeAction.Phone -> runOnPhone()
        }
    }

    /** Remember the address, switch to server mode, and hand it to the browser. */
    private fun openServer(address: String) {
        save(ModeSwitch.openedServer(state, address))
        openInBrowser(address)
        // Coming back from the browser lands on server mode's own screen, with
        // the phone explorer one tap away on it.
        nav?.navigate(serverHome()) { popUpTo(0) { inclusive = true } }
    }

    private fun runOnPhone() {
        save(ModeSwitch.toPhone(state))
        nav?.navigate(EXPLORER) { popUpTo(0) { inclusive = true } }
    }

    private fun save(next: ModeState) {
        state = next
        store.save(next)
    }

    private fun serverHome() = SERVER_HOME

    @Composable
    private fun Explorer(onOpenServer: () -> Unit, onAbout: () -> Unit) {
        val context = LocalContext.current.applicationContext
        val data by produceState<ExplorerData?>(null) { value = withContext(Dispatchers.Default) { ExplorerData.get(context) } }
        val loaded = data
        if (loaded == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(getString(R.string.loading), fontFamily = Mono, fontSize = 13.sp, color = LocalPalette.current.muted)
            }
            return
        }
        val server = remember(state) { state.server }
        ExplorerScreen(
            data = loaded,
            version = BuildConfig.VERSION_NAME,
            modeLine = ModeSwitch.describe(ModeSwitch.toPhone(state)),
            serverLabel = server?.let { getString(R.string.open_my_server_at, ModeSwitch.hostOf(it)) } ?: getString(R.string.open_my_server),
            onOpenServer = onOpenServer,
            onAbout = onAbout,
        )
    }

    companion object {
        const val ACTION_OPEN_SERVER = "io.github.chinmay28.bip39explorer.OPEN_SERVER"
        const val ACTION_RUN_ON_PHONE = "io.github.chinmay28.bip39explorer.RUN_ON_PHONE"
        private const val SETUP = "setup"
        private const val SERVER_HOME = "server"
        private const val ASK_SERVER = "server/ask"
        private const val EXPLORER = "explorer"

        private fun setupRoute(preselect: AppMode?, ask: Boolean): String = when {
            ask -> ASK_SERVER
            preselect == AppMode.SERVER -> SERVER_HOME
            else -> SETUP
        }
    }
}
