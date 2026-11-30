package io.github.chinmay28.bip39explorer

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Hands an http(s) address to the phone's browser: an explicit ACTION_VIEW
 * the person sees, from an app that has no network of its own. Starting
 * another app's activity needs no permission, so this is how "Connect to a
 * server" works without the app ever holding INTERNET. Callers pass only
 * addresses ServerAddress accepted, or the app's own source link.
 */
fun Activity.openInBrowser(url: String): Boolean =
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE))
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        false
    }
