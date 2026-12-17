package com.nunziotech.koradest.feature.korapet.scene

import androidx.compose.ui.graphics.Color
import com.nunziotech.koradest.feature.korapet.PetAction
import com.nunziotech.koradest.feature.korapet.PetMood

internal const val TwoPi = 6.2831855f

internal class SceneFrame(
    val phase: Float,
    val progress: Float,
    val yaw: Float,
    val activity: PetAction?,
    val mood: PetMood,
    val growth: Int,
    val dark: Boolean,
)

internal class ScenePalette(
    val wallTop: Color,
    val wallBottom: Color,
    val floorFar: Color,
    val floorNear: Color,
    val seam: Color,
    val baseboard: Color,
    val rug: Color,
    val rugRing: Color,
    val skyTop: Color,
    val skyBottom: Color,
    val frame: Color,
)

internal val LightScenePalette = ScenePalette(
    wallTop = Color(0xFFF1E7D3),
    wallBottom = Color(0xFFDCCBAE),
    floorFar = Color(0xFFB98A5E),
    floorNear = Color(0xFF8A5E3A),
    seam = Color(0xFF4A2F1A),
    baseboard = Color(0xFFFFF8EA),
    rug = Color(0xFF5CC6BE),
    rugRing = Color(0xFFF7F0DD),
    skyTop = Color(0xFF8FD3FF),
    skyBottom = Color(0xFFE4F5FF),
    frame = Color(0xFF6B4527),
)

internal val DarkScenePalette = ScenePalette(
    wallTop = Color(0xFF2A3347),
    wallBottom = Color(0xFF3A455C),
    floorFar = Color(0xFF55402D),
    floorNear = Color(0xFF2E2217),
    seam = Color(0xFF120C07),
    baseboard = Color(0xFF68738A),
    rug = Color(0xFF1F7C79),
    rugRing = Color(0xFFB9C4D6),
    skyTop = Color(0xFF0B1730),
    skyBottom = Color(0xFF28406B),
    frame = Color(0xFF3B2A1B),
)

internal val OwlLight = Color(0xFF45C3BA)
internal val OwlBase = Color(0xFF1F8F8C)
internal val OwlDark = Color(0xFF0B4F52)
internal val OwlTired = Color(0xFF5E8C9A)
internal val BellyLight = Color(0xFFFFF4DA)
internal val BellyShade = Color(0xFFD9C79C)
internal val BeakLight = Color(0xFFFFC04D)
internal val BeakDark = Color(0xFFE0701A)
internal val Gold = Color(0xFFFFD54A)
