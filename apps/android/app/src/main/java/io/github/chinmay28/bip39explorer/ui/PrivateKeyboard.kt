package io.github.chinmay28.bip39explorer.ui

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import io.github.chinmay28.bip39explorer.core.KeyboardPrivacy

/**
 * Every text field inside [content] asks the keyboard for incognito typing
 * (`IME_FLAG_NO_PERSONALIZED_LEARNING`) and no suggestions
 * ([KeyboardPrivacy]). Every word typed into the explorer is a BIP-39 word,
 * and a keyboard that learns — many sync what they learn — is the one place a
 * seed could leak from this app. The whole app is wrapped once, so a field
 * added later cannot forget.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PrivateKeyboard(content: @Composable () -> Unit) {
    InterceptPlatformTextInput(
        interceptor = { request, nextHandler ->
            val privateRequest = object : PlatformTextInputMethodRequest {
                override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
                    val connection = request.createInputConnection(outAttributes)
                    outAttributes.imeOptions = KeyboardPrivacy.imeOptions(outAttributes.imeOptions)
                    outAttributes.inputType = KeyboardPrivacy.inputType(outAttributes.inputType)
                    return connection
                }
            }
            nextHandler.startInputMethod(privateRequest)
        },
        content = content,
    )
}
