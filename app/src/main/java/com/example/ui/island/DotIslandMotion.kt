package com.example.ui.island

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences

object DotIslandMotion {

    fun isReducedMotionEnabled(context: Context): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        if (scale <= 0f) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            !ValueAnimator.areAnimatorsEnabled()
        } else {
            false
        }
    }

    @Composable
    fun rememberReducedMotion(): Boolean {
        val context = LocalContext.current
        return remember(context) { isReducedMotionEnabled(context) }
    }

    fun dpSpring(prefs: IslandPreferences, reducedMotion: Boolean = false): FiniteAnimationSpec<Dp> {
        if (reducedMotion) return snap()
        val speedFactor = prefs.animationSpeed.coerceIn(0.6f, 1.6f)
        val intensityFactor = prefs.animationIntensity.coerceIn(0.5f, 1.4f)
        val baseDamping = prefs.animationProfile.dampingRatio
        val adjustedDamping = (baseDamping - (intensityFactor - 1f) * 0.12f).coerceIn(0.56f, 0.94f)
        val adjustedStiffness = (prefs.animationProfile.stiffness * speedFactor).coerceIn(180f, 900f)

        return spring(
            dampingRatio = adjustedDamping,
            stiffness = adjustedStiffness,
        )
    }

    fun floatSpring(prefs: IslandPreferences, reducedMotion: Boolean = false): FiniteAnimationSpec<Float> {
        if (reducedMotion) return snap()
        val speedFactor = prefs.animationSpeed.coerceIn(0.6f, 1.6f)
        val adjustedStiffness = (prefs.animationProfile.stiffness * speedFactor).coerceIn(180f, 900f)
        return spring(
            dampingRatio = prefs.animationProfile.dampingRatio,
            stiffness = adjustedStiffness,
        )
    }

    fun contentTween(prefs: IslandPreferences, reducedMotion: Boolean = false): FiniteAnimationSpec<Float> {
        if (reducedMotion) return snap()
        val speedFactor = prefs.animationSpeed.coerceIn(0.6f, 1.6f)
        val baseDuration = when (prefs.animationProfile) {
            AnimationProfile.BALANCED -> 195
            AnimationProfile.SMOOTH -> 260
            AnimationProfile.ULTRA -> 225
        }
        return tween(
            durationMillis = (baseDuration / speedFactor).toInt().coerceIn(100, 420),
            easing = FastOutSlowInEasing,
        )
    }

    fun scaleSpring(prefs: IslandPreferences, reducedMotion: Boolean = false): FiniteAnimationSpec<Float> {
        if (reducedMotion) return snap()
        return spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 420f * prefs.animationSpeed.coerceIn(0.6f, 1.6f),
        )
    }
}

