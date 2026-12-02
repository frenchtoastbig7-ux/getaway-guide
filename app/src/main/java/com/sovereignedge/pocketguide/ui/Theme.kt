package com.sovereignedge.pocketguide.ui

import androidx.compose.runtime.getValue
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The look borrows the mood of the game's marketing (a Florida sunset: hot pink, orange and violet, heavy slanted
// titles) without using any of its artwork, logo or lettering. Every colour, shape and drawing here is original.
val SunsetOrange = Color(0xFFFFA63D)
val SunsetPink = Color(0xFFFF4F9A)
val SunsetViolet = Color(0xFF8B45F5)
val SunsetTeal = Color(0xFF4FE3D6)

/** Orange through pink to violet, left to right: used for titles, progress bars and the main buttons. */
fun sunsetBrush(): Brush = Brush.horizontalGradient(listOf(SunsetOrange, SunsetPink, SunsetViolet))

private val DarkColors = darkColorScheme(
    primary = SunsetPink,
    onPrimary = Color(0xFF2A0418),
    primaryContainer = Color(0xFF6B1640),
    onPrimaryContainer = Color(0xFFFFD9E6),
    secondary = SunsetTeal,
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF0F4F4A),
    onSecondaryContainer = Color(0xFFB4F3EC),
    tertiary = SunsetOrange,
    onTertiary = Color(0xFF432C00),
    background = Color(0xFF120A24),
    onBackground = Color(0xFFF1E6FA),
    surface = Color(0xFF120A24),
    onSurface = Color(0xFFF1E6FA),
    surfaceVariant = Color(0xFF3B2C57),
    onSurfaceVariant = Color(0xFFCDBFE0),
    surfaceContainerLowest = Color(0xFF0C0619),
    surfaceContainerLow = Color(0xFF1B1133),
    surfaceContainer = Color(0xFF21153C),
    surfaceContainerHigh = Color(0xFF2B1C4A),
    surfaceContainerHighest = Color(0xFF362558),
    outline = Color(0xFF9483AD),
    outlineVariant = Color(0xFF47376A),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFFB8246A),
    secondary = Color(0xFF00696A),
    tertiary = Color(0xFF9A5B00),
    background = Color(0xFFFFF6F9),
    surface = Color(0xFFFFF6F9),
)

private val GuideShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/** The system's condensed face, heavy and slanted, for titles. A stock Android font, not the game's lettering. */
private val Display = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), weight = FontWeight.Black, style = FontStyle.Italic),
    Font(DeviceFontFamilyName("sans-serif-condensed"), weight = FontWeight.Bold, style = FontStyle.Italic),
)

private val GuideTypography = Typography().let { base ->
    fun display(style: androidx.compose.ui.text.TextStyle) =
        style.copy(fontFamily = Display, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = 0.5.sp)
    base.copy(
        displayLarge = display(base.displayLarge),
        displayMedium = display(base.displayMedium),
        displaySmall = display(base.displaySmall),
        headlineLarge = display(base.headlineLarge),
        headlineMedium = display(base.headlineMedium),
        headlineSmall = display(base.headlineSmall),
        titleLarge = display(base.titleLarge),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp),
    )
}

/** Whether the app should draw dark for [themeMode] ("system", "light" or "dark"). */
@Composable
fun isDarkTheme(themeMode: String): Boolean = when (themeMode) {
    "dark" -> true
    "light" -> false
    else -> isSystemInDarkTheme()
}

@Composable
fun PocketGuideTheme(themeMode: String = "dark", content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDarkTheme(themeMode)) DarkColors else LightColors,
        shapes = GuideShapes,
        typography = GuideTypography,
        content = content,
    )
}

/** A progress bar filled with the sunset gradient. */
@Composable
fun SunsetBar(fraction: Float, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    // A tick springs the bar forward instead of jumping.
    val shown by androidx.compose.animation.core.animateFloatAsState(fraction, com.sovereignedge.pocketguide.ui.common.Springs.pop(), label = "bar")
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = radius)
        val filled = size.width * shown.coerceIn(0f, 1f)
        if (filled > 0f) drawRoundRect(sunsetBrush(), size = Size(filled.coerceAtLeast(size.height), size.height), cornerRadius = radius)
    }
}

/**
 * A dusk sky with a striped setting sun over water, drawn in code for the home screen's header.
 * Original artwork in a generic retro-sunset idiom.
 */
fun DrawScope.drawSunsetScene() {
    val horizon = size.height * 0.72f
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1160), Color(0xFF8B2F9E), SunsetPink, SunsetOrange), endY = horizon), size = Size(size.width, horizon))
    val radius = size.height * 0.34f
    val sun = Offset(size.width * 0.72f, horizon - radius * 0.35f)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFF0A8), SunsetOrange, SunsetPink), startY = sun.y - radius, endY = sun.y + radius), radius, sun)
    // Dark bands across the lower half of the sun, widening towards the horizon.
    for (i in 0 until 5) {
        val y = sun.y + radius * (0.05f + i * 0.17f)
        if (y < horizon) drawRect(Color(0xFF8B2F9E).copy(alpha = 0.9f), Offset(sun.x - radius, y), Size(radius * 2, radius * (0.035f + i * 0.02f)))
    }
    drawRect(Brush.verticalGradient(listOf(Color(0xFF3A1470), Color(0xFF120A24)), startY = horizon), Offset(0f, horizon), Size(size.width, size.height - horizon))
    // The sun's reflection: short bright dashes on the water.
    for (i in 0 until 6) {
        val y = horizon + (size.height - horizon) * (0.12f + i * 0.15f)
        val half = radius * (0.9f - i * 0.12f)
        drawRect(SunsetOrange.copy(alpha = 0.55f - i * 0.07f), Offset(sun.x - half, y), Size(half * 2, 2.dp.toPx()))
    }
}
