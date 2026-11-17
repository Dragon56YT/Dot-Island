package com.example.ui.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import com.example.data.prefs.AnimationProfile
import com.example.data.prefs.IslandPreferences

object DotIslandMotion {

    fun dpSpring(prefs: IslandPreferences): FiniteAnimationSpec<Dp> {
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

    fun floatSpring(prefs: IslandPreferences): FiniteAnimationSpec<Float> {
        val speedFactor = prefs.animationSpeed.coerceIn(0.6f, 1.6f)
        val adjustedStiffness = (prefs.animationProfile.stiffness * speedFactor).coerceIn(180f, 900f)
        return spring(
            dampingRatio = prefs.animationProfile.dampingRatio,
            stiffness = adjustedStiffness,
        )
    }

    fun contentTween(prefs: IslandPreferences): TweenSpec<Float> {
        val speedFactor = prefs.animationSpeed.coerceIn(0.6f, 1.6f)
        val baseDuration = when (prefs.animationProfile) {
            AnimationProfile.BALANCED -> 210
            AnimationProfile.SMOOTH -> 280
            AnimationProfile.ULTRA -> 240
        }
        return tween(durationMillis = (baseDuration / speedFactor).toInt().coerceIn(110, 420))
    }

    fun scaleSpring(prefs: IslandPreferences): FiniteAnimationSpec<Float> =
        spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 420f * prefs.animationSpeed.coerceIn(0.6f, 1.6f),
        )
}
