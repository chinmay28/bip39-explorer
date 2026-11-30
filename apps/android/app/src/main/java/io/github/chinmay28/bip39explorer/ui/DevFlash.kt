package io.github.chinmay28.bip39explorer.ui

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import io.github.chinmay28.bip39explorer.R
import io.github.chinmay28.bip39explorer.core.DevFlashTimeline
import kotlinx.coroutines.delay

/** The developer badge in its 44dp target: 36dp, at 80%, ringed by a hairline — the web's `.dev-mark`. */
@Composable
fun DevBadge(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = stringResource(R.string.dev_badge), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.dev_badge),
            contentDescription = stringResource(R.string.dev_badge),
            modifier = Modifier
                .size(36.dp)
                .alpha(0.8f)
                .border(1.dp, p.border, CircleShape)
                .clip(CircleShape)
                .background(Palette.BADGE_PLATE),
        )
    }
}

/**
 * The badge thrown up full screen for three seconds — the native twin of
 * the page's `.dev-flash`, on [DevFlashTimeline]'s clock: the veil (the
 * background at 78%) fades in, holds and out, the badge lands with a small
 * overshoot. A tap or Back ends it. With animations off in the system the
 * badge is shown still, as `prefers-reduced-motion` drops the scale.
 */
@Composable
fun DevFlashOverlay(onDone: () -> Unit) {
    val p = LocalPalette.current
    val clock = remember { Animatable(0f) }
    val animated = remember { ValueAnimator.areAnimatorsEnabled() }
    LaunchedEffect(Unit) {
        if (animated) {
            clock.animateTo(1f, tween(DevFlashTimeline.DURATION_MS.toInt(), easing = LinearEasing))
        } else {
            clock.snapTo(0.5f)
            delay(DevFlashTimeline.DURATION_MS)
        }
        onDone()
    }
    BackHandler(onBack = onDone)
    val t = clock.value
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .alpha(DevFlashTimeline.veilAlpha(t))
            .background(p.bg.copy(alpha = 0.78f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        // min(64vmin, 26rem), as the page sizes it.
        val side = min(min(maxWidth, maxHeight) * 0.64f, 416.dp)
        Column(
            Modifier.scale(if (animated) DevFlashTimeline.badgeScale(t) else 1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.dev_badge_full),
                contentDescription = stringResource(R.string.dev_badge_full),
                modifier = Modifier
                    .size(side)
                    .shadow(12.dp, CircleShape)
                    .border(1.dp, p.border, CircleShape)
                    .clip(CircleShape)
                    .background(Palette.BADGE_PLATE),
            )
            Text(stringResource(R.string.dev_handle), fontFamily = Mono, fontSize = 16.sp, letterSpacing = 1.3.sp, color = p.muted)
        }
    }
}
