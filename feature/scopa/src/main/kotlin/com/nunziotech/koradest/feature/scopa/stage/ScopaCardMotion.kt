package com.nunziotech.koradest.feature.scopa.stage

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.delay

internal class CardMotion(initial: Pose) {

    private val progress = Animatable(1f)
    private var from = initial
    private var to = initial
    private var arc = 0f
    private var fresh = true
    var zone: CardZone? = null
    private var version by mutableIntStateOf(0)

    fun consumeFresh(): Boolean {
        val value = fresh
        fresh = false
        return value
    }

    fun current(): Pose {
        val stamp = version
        val t = if (stamp >= 0) progress.value else 0f
        val hop = arc * sin(PI.toFloat() * t)
        return Pose(
            x = lerp(from.x, to.x, t),
            y = lerp(from.y, to.y, t),
            rotation = lerp(from.rotation, to.rotation, t),
            flip = lerp(from.flip, to.flip, t),
            scale = lerp(from.scale, to.scale, t),
            lift = maxOf(lerp(from.lift, to.lift, t), hop),
        )
    }

    suspend fun moveTo(target: Pose, delayMillis: Int, durationMillis: Int, hop: Float) {
        from = current()
        to = target
        arc = hop
        version += 1
        if (durationMillis <= 0) {
            progress.snapTo(1f)
            return
        }
        progress.snapTo(0f)
        if (delayMillis > 0) delay(delayMillis.toLong())
        progress.animateTo(1f, tween(durationMillis, easing = ThrowEasing))
    }

    private companion object {
        val ThrowEasing = CubicBezierEasing(0.22f, 0.85f, 0.25f, 1.04f)
    }
}
