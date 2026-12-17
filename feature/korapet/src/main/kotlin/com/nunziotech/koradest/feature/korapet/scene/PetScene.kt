package com.nunziotech.koradest.feature.korapet.scene

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import com.nunziotech.koradest.feature.korapet.PetAction
import com.nunziotech.koradest.feature.korapet.PetMood
import com.nunziotech.koradest.feature.korapet.PetStage
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

private const val LoopMillis = 6_000
private const val ActivityMillis = 2_600
private const val ReducedHoldMillis = 1_400L
private const val YawSensitivity = 220f
private const val EatingStart = 0.15f

@Composable
fun PetScene(
    stage: PetStage,
    mood: PetMood,
    activity: PetAction?,
    activityToken: Int,
    reducedEffects: Boolean,
    description: String,
    modifier: Modifier = Modifier,
) {
    val palette = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) DarkScenePalette else LightScenePalette
    val dark = palette === DarkScenePalette
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    val yaw = remember { Animatable(0f) }
    val progress = remember { Animatable(1f) }
    val transition = rememberInfiniteTransition(label = "pet_scene")
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LoopMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "pet_phase",
    )
    LaunchedEffect(activityToken, reducedEffects) {
        if (activityToken == 0) return@LaunchedEffect
        progress.snapTo(0f)
        if (reducedEffects) {
            progress.snapTo(0.5f)
            delay(ReducedHoldMillis)
            progress.snapTo(1f)
        } else {
            progress.animateTo(1f, tween(ActivityMillis, easing = LinearEasing))
        }
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .semantics { contentDescription = description }
            .pointerInput(reducedEffects) {
                if (reducedEffects) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { scope.launch { yaw.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 90f)) } },
                    onDragCancel = { scope.launch { yaw.animateTo(0f) } },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        scope.launch { yaw.snapTo((yaw.value + amount / YawSensitivity).coerceIn(-1f, 1f)) }
                    },
                )
            },
    ) {
        val running = activity != null && progress.value < 1f
        val frame = SceneFrame(
            phase = if (reducedEffects) 0f else phase.value,
            progress = progress.value,
            yaw = if (reducedEffects) 0f else yaw.value,
            activity = if (running) activity else null,
            mood = mood,
            growth = stage.ordinal,
            dark = dark,
        )
        drawRoom(palette, frame)
        val owl = owlGeometry(frame)
        val eating = if (frame.activity == PetAction.Feed && frame.progress > EatingStart) {
            abs(sin(frame.progress * TwoPi * 4f))
        } else {
            0f
        }
        drawOwl(frame, owl, eating)
        when (frame.activity) {
            PetAction.Feed -> drawFeedProps(owl, frame.progress)
            PetAction.Hotel -> drawHotelProps(owl, frame.progress, measurer)
            PetAction.Train -> drawTrainProps(owl, frame.progress)
            PetAction.Clean -> drawCleanProps(owl, frame.progress)
            null -> Unit
        }
    }
}
