package com.nunziotech.koradest.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

enum class ThemeAccent { CLASSIC, AZURE, ROSE }

internal data class TonalSeed(
    val primaryHue: Float,
    val primaryChroma: Float,
    val secondaryHue: Float,
    val tertiaryHue: Float,
    val neutralHue: Float,
)

internal val AzureSeed = TonalSeed(
    primaryHue = 250f,
    primaryChroma = 52f,
    secondaryHue = 245f,
    tertiaryHue = 200f,
    neutralHue = 250f,
)

internal val RoseSeed = TonalSeed(
    primaryHue = 355f,
    primaryChroma = 58f,
    secondaryHue = 350f,
    tertiaryHue = 40f,
    neutralHue = 355f,
)

private const val SecondaryChroma = 18f
private const val TertiaryChroma = 34f
private const val NeutralChroma = 3f
private const val NeutralVariantChroma = 8f
private const val WhiteX = 0.95047
private const val WhiteZ = 1.08883
private const val Epsilon = 216.0 / 24389.0
private const val Kappa = 24389.0 / 27.0
private const val GamutTolerance = 0.0005
private const val ChromaSearchSteps = 24

private fun labInverse(t: Double): Double {
    val cube = t * t * t
    return if (cube > Epsilon) cube else (116.0 * t - 16.0) / Kappa
}

private fun encodeChannel(linear: Double): Double {
    val clamped = linear.coerceIn(0.0, 1.0)
    return if (clamped <= 0.0031308) 12.92 * clamped else 1.055 * clamped.pow(1.0 / 2.4) - 0.055
}

private fun linearRgb(tone: Double, chroma: Double, hueDegrees: Double): DoubleArray {
    val hue = Math.toRadians(hueDegrees)
    val fy = (tone + 16.0) / 116.0
    val fx = fy + chroma * cos(hue) / 500.0
    val fz = fy - chroma * sin(hue) / 200.0
    val x = WhiteX * labInverse(fx)
    val y = if (tone > Kappa * Epsilon) fy * fy * fy else tone / Kappa
    val z = WhiteZ * labInverse(fz)
    return doubleArrayOf(
        3.2404542 * x - 1.5371385 * y - 0.4985314 * z,
        -0.9692660 * x + 1.8760108 * y + 0.0415560 * z,
        0.0556434 * x - 0.2040259 * y + 1.0572252 * z,
    )
}

private fun inGamut(rgb: DoubleArray): Boolean =
    rgb.all { it >= -GamutTolerance && it <= 1.0 + GamutTolerance }

internal fun tonalColor(hue: Float, chroma: Float, tone: Float): Color {
    if (tone <= 0f) return Color.Black
    if (tone >= 100f) return Color.White
    var low = 0.0
    var high = chroma.toDouble()
    var best = linearRgb(tone.toDouble(), 0.0, hue.toDouble())
    if (inGamut(linearRgb(tone.toDouble(), high, hue.toDouble()))) {
        best = linearRgb(tone.toDouble(), high, hue.toDouble())
    } else {
        repeat(ChromaSearchSteps) {
            val mid = (low + high) / 2.0
            val candidate = linearRgb(tone.toDouble(), mid, hue.toDouble())
            if (inGamut(candidate)) {
                low = mid
                best = candidate
            } else {
                high = mid
            }
        }
    }
    return Color(
        red = encodeChannel(best[0]).toFloat(),
        green = encodeChannel(best[1]).toFloat(),
        blue = encodeChannel(best[2]).toFloat(),
    )
}

private class Palette(private val seed: TonalSeed) {
    fun primary(tone: Float) = tonalColor(seed.primaryHue, seed.primaryChroma, tone)
    fun secondary(tone: Float) = tonalColor(seed.secondaryHue, SecondaryChroma, tone)
    fun tertiary(tone: Float) = tonalColor(seed.tertiaryHue, TertiaryChroma, tone)
    fun neutral(tone: Float) = tonalColor(seed.neutralHue, NeutralChroma, tone)
    fun neutralVariant(tone: Float) = tonalColor(seed.neutralHue, NeutralVariantChroma, tone)
}

internal fun tonalLightScheme(seed: TonalSeed, highContrast: Boolean = false): ColorScheme {
    val p = Palette(seed)
    val strong = if (highContrast) 20f else 40f
    val ink = if (highContrast) 0f else 10f
    return lightColorScheme(
        primary = p.primary(strong),
        onPrimary = p.primary(100f),
        primaryContainer = p.primary(90f),
        onPrimaryContainer = p.primary(ink),
        inversePrimary = p.primary(80f),
        secondary = p.secondary(strong),
        onSecondary = p.secondary(100f),
        secondaryContainer = p.secondary(90f),
        onSecondaryContainer = p.secondary(ink),
        tertiary = p.tertiary(strong),
        onTertiary = p.tertiary(100f),
        tertiaryContainer = p.tertiary(90f),
        onTertiaryContainer = p.tertiary(ink),
        background = p.neutral(98f),
        onBackground = p.neutral(ink),
        surface = p.neutral(98f),
        onSurface = p.neutral(ink),
        surfaceVariant = p.neutralVariant(90f),
        onSurfaceVariant = p.neutralVariant(if (highContrast) 10f else 30f),
        surfaceTint = p.primary(strong),
        inverseSurface = p.neutral(20f),
        inverseOnSurface = p.neutral(95f),
        error = if (highContrast) Color(0xFF8C0009) else Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = p.neutralVariant(if (highContrast) 30f else 50f),
        outlineVariant = p.neutralVariant(if (highContrast) 50f else 80f),
        scrim = Color.Black,
        surfaceBright = p.neutral(98f),
        surfaceDim = p.neutral(87f),
        surfaceContainerLowest = p.neutral(100f),
        surfaceContainerLow = p.neutral(96f),
        surfaceContainer = p.neutral(94f),
        surfaceContainerHigh = p.neutral(92f),
        surfaceContainerHighest = p.neutral(90f),
    )
}

internal fun tonalDarkScheme(seed: TonalSeed, highContrast: Boolean = false): ColorScheme {
    val p = Palette(seed)
    val strong = if (highContrast) 95f else 80f
    val ink = if (highContrast) 100f else 90f
    return darkColorScheme(
        primary = p.primary(strong),
        onPrimary = p.primary(20f),
        primaryContainer = p.primary(30f),
        onPrimaryContainer = p.primary(ink),
        inversePrimary = p.primary(40f),
        secondary = p.secondary(strong),
        onSecondary = p.secondary(20f),
        secondaryContainer = p.secondary(30f),
        onSecondaryContainer = p.secondary(ink),
        tertiary = p.tertiary(strong),
        onTertiary = p.tertiary(20f),
        tertiaryContainer = p.tertiary(30f),
        onTertiaryContainer = p.tertiary(ink),
        background = p.neutral(6f),
        onBackground = p.neutral(ink),
        surface = p.neutral(6f),
        onSurface = p.neutral(ink),
        surfaceVariant = p.neutralVariant(30f),
        onSurfaceVariant = p.neutralVariant(if (highContrast) 95f else 80f),
        surfaceTint = p.primary(strong),
        inverseSurface = p.neutral(90f),
        inverseOnSurface = p.neutral(20f),
        error = if (highContrast) Color(0xFFFFD2CC) else Color(0xFFFFB4AB),
        onError = if (highContrast) Color(0xFF410002) else Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = p.neutralVariant(if (highContrast) 80f else 60f),
        outlineVariant = p.neutralVariant(if (highContrast) 60f else 30f),
        scrim = Color.Black,
        surfaceBright = p.neutral(24f),
        surfaceDim = p.neutral(6f),
        surfaceContainerLowest = p.neutral(4f),
        surfaceContainerLow = p.neutral(10f),
        surfaceContainer = p.neutral(12f),
        surfaceContainerHigh = p.neutral(17f),
        surfaceContainerHighest = p.neutral(22f),
    )
}

internal val AzureLightColors: ColorScheme = tonalLightScheme(AzureSeed)
internal val AzureDarkColors: ColorScheme = tonalDarkScheme(AzureSeed)
internal val RoseLightColors: ColorScheme = tonalLightScheme(RoseSeed)
internal val RoseDarkColors: ColorScheme = tonalDarkScheme(RoseSeed)

internal val AzureHighContrastLightColors: ColorScheme = tonalLightScheme(AzureSeed, highContrast = true)
internal val AzureHighContrastDarkColors: ColorScheme = tonalDarkScheme(AzureSeed, highContrast = true)
internal val RoseHighContrastLightColors: ColorScheme = tonalLightScheme(RoseSeed, highContrast = true)
internal val RoseHighContrastDarkColors: ColorScheme = tonalDarkScheme(RoseSeed, highContrast = true)
