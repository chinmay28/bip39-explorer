package io.github.chinmay28.bip39explorer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.R
import io.github.chinmay28.bip39explorer.core.AppMode
import io.github.chinmay28.bip39explorer.core.ServerAddress

/**
 * The first screen — SAND Vault's two cards, in the explorer's colours.
 *
 * *Connect to a server* never connects: this app holds no network permission
 * at all. The card says so and, given an address, hands it to the phone's
 * browser. *Run on this phone* is the native explorer. In server mode this is
 * also the screen a launch opens on, the address filled in, so the phone
 * explorer is always one tap away.
 *
 * @param onBack set when this screen was opened from the explorer to ask for
 *   an address: Back returns there with nothing changed.
 */
@Composable
fun SetupScreen(
    preselect: AppMode?,
    rememberedAddress: String?,
    currentMode: String?,
    version: String,
    onOpenServer: (address: String) -> Unit,
    onRunOnPhone: () -> Unit,
    onBack: (() -> Unit)?,
) {
    val p = LocalPalette.current
    var mode by rememberSaveable { mutableStateOf(preselect) }
    var address by rememberSaveable { mutableStateOf(rememberedAddress.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var flashing by rememberSaveable { mutableStateOf(false) }
    if (onBack != null) BackHandler(onBack = onBack)

    fun go() {
        when (mode) {
            AppMode.PHONE -> onRunOnPhone()
            AppMode.SERVER -> ServerAddress.parse(address).fold(
                onSuccess = { error = null; address = it; onOpenServer(it) },
                onFailure = { error = it.message },
            )
            null -> Unit
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .then(if (flashing) Modifier.blur(14.dp) else Modifier)
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Image(painterResource(R.drawable.bip_logo), contentDescription = null, modifier = Modifier.size(56.dp))
            Text(
                stringResource(R.string.app_name),
                Modifier.padding(top = 10.dp),
                fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = p.text,
            )
            Text(
                stringResource(R.string.tagline).uppercase(),
                fontFamily = Mono, fontSize = 11.sp, letterSpacing = 2.2.sp, color = p.muted, textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.setup_intro),
                Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp),
                fontSize = 14.sp, color = p.muted,
            )

            ModeCard(
                selected = mode == AppMode.SERVER,
                title = stringResource(R.string.setup_server_title),
                body = stringResource(R.string.setup_server_body),
                onClick = { mode = AppMode.SERVER },
            ) {
                if (mode == AppMode.SERVER) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it.take(ServerAddress.MAX_LENGTH); error = null },
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Mono, fontSize = 15.sp),
                        label = { Text(stringResource(R.string.setup_address)) },
                        supportingText = { Text(error ?: stringResource(R.string.setup_address_hint)) },
                        isError = error != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { go() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = p.primary,
                            unfocusedBorderColor = p.border,
                            focusedLabelColor = p.muted,
                            cursorColor = p.text,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ModeCard(
                selected = mode == AppMode.PHONE,
                title = stringResource(R.string.setup_phone_title),
                body = stringResource(R.string.setup_phone_body),
                onClick = { mode = AppMode.PHONE },
            )

            Button(
                onClick = ::go,
                enabled = mode != null && !(mode == AppMode.SERVER && address.isBlank()),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            ) {
                Text(stringResource(if (mode == AppMode.SERVER) R.string.setup_open_browser else R.string.setup_continue))
            }
            if (currentMode != null) {
                Text(
                    stringResource(R.string.setup_now, currentMode),
                    Modifier.padding(top = 12.dp), fontFamily = Mono, fontSize = 11.sp, color = p.muted,
                )
            }
            Text(
                stringResource(R.string.setup_version, version),
                Modifier.padding(top = 8.dp), fontFamily = Mono, fontSize = 11.sp, color = p.muted,
            )
            Spacer(Modifier.height(16.dp))
            DevBadge(onClick = { flashing = true })
        }
        if (flashing) DevFlashOverlay(onDone = { flashing = false })
    }
}

@Composable
private fun ModeCard(
    selected: Boolean,
    title: String,
    body: String,
    onClick: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected; role = Role.RadioButton },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(Radius),
        colors = CardDefaults.outlinedCardColors(containerColor = if (selected) p.primary.copy(alpha = 0.12f).compositeOver(p.surface) else p.surface),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) p.primary else p.border),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontFamily = Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = p.text)
            Text(body, Modifier.padding(top = 6.dp), fontSize = 13.sp, color = p.muted)
            extra()
        }
    }
}
