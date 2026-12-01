package com.herberthorst.bibelquiz.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.herberthorst.bibelquiz.data.ThemeMode

private val Navy = Color(0xFF22406E)
private val NavyLight = Color(0xFF3F649B)
private val Gold = Color(0xFFD99A1E)

/** Helles Design: kühles, klares Blau-Grau statt Beige. */
private val LightColors = lightColorScheme(
    primary = Color(0xFF2E4F8F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FA),
    onPrimaryContainer = Color(0xFF0D2552),
    secondary = Gold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE6B5),
    onSecondaryContainer = Color(0xFF3B2800),
    tertiary = Color(0xFF2F7D5B),
    tertiaryContainer = Color(0xFFCDEBDC),
    onTertiaryContainer = Color(0xFF0B3524),
    background = Color(0xFFEDF1F7),
    onBackground = Color(0xFF151B26),
    surface = Color(0xFFEDF1F7),
    onSurface = Color(0xFF151B26),
    surfaceVariant = Color(0xFFDDE3EE),
    onSurfaceVariant = Color(0xFF4F5A6E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F8FC),
    surfaceContainer = Color(0xFFE4E9F2),
    surfaceContainerHigh = Color(0xFFDCE2EC),
    surfaceContainerHighest = Color(0xFFD3DAE6),
    outline = Color(0xFFA9B3C4),
    outlineVariant = Color(0xFFD3DAE6),
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C4F0),
    onPrimary = Color(0xFF0E2547),
    primaryContainer = Color(0xFF2B4C7E),
    onPrimaryContainer = Color(0xFFD8E3F7),
    secondary = Color(0xFFE8BB5E),
    onSecondary = Color(0xFF3D2A00),
    secondaryContainer = Color(0xFF5A4205),
    onSecondaryContainer = Color(0xFFF6E3BC),
    tertiary = Color(0xFF8FD3B2),
    tertiaryContainer = Color(0xFF175239),
    onTertiaryContainer = Color(0xFFCDEBDC),
    background = Color(0xFF11151D),
    onBackground = Color(0xFFE6E2DA),
    surface = Color(0xFF11151D),
    onSurface = Color(0xFFE6E2DA),
    surfaceVariant = Color(0xFF2C3240),
    onSurfaceVariant = Color(0xFFC0C6D4),
    // Karten sollen sich im Dunkelmodus vom Hintergrund abheben.
    surfaceContainerLowest = Color(0xFF1B2130),
    surfaceContainerLow = Color(0xFF181D27),
    surfaceContainer = Color(0xFF1C2230),
    surfaceContainerHigh = Color(0xFF242B3A),
    surfaceContainerHighest = Color(0xFF2E3647),
    outline = Color(0xFF6E7586),
    outlineVariant = Color(0xFF3A4152),
    error = Color(0xFFF2B8B5),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
)

/** Zusätzliche Farben für Richtig/Falsch-Feedback und Verläufe. */
@Immutable
data class QuizColors(
    val correct: Color,
    val correctContainer: Color,
    val onCorrectContainer: Color,
    val wrong: Color,
    val wrongContainer: Color,
    val onWrongContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
)

private val LightQuizColors = QuizColors(
    correct = Color(0xFF2F7D5B),
    correctContainer = Color(0xFFD5EFE2),
    onCorrectContainer = Color(0xFF0B3524),
    wrong = Color(0xFFC0392B),
    wrongContainer = Color(0xFFFADBD6),
    onWrongContainer = Color(0xFF4A0F08),
    heroStart = Navy,
    heroEnd = NavyLight,
)

private val DarkQuizColors = QuizColors(
    correct = Color(0xFF7FD1A8),
    correctContainer = Color(0xFF1C4A35),
    onCorrectContainer = Color(0xFFD5EFE2),
    wrong = Color(0xFFFF9A8C),
    wrongContainer = Color(0xFF5C1D16),
    onWrongContainer = Color(0xFFFADBD6),
    heroStart = Color(0xFF243F6A),
    heroEnd = Color(0xFF34588F),
)

val LocalQuizColors = staticCompositionLocalOf { LightQuizColors }

private val AppTypography = Typography().let { base ->
    base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Schrift für Bibelzitate und Fragen. */
val QuoteStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontWeight = FontWeight.Medium,
    fontSize = 22.sp,
    lineHeight = 31.sp,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BibelQuizTheme(themeMode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalQuizColors provides if (dark) DarkQuizColors else LightQuizColors) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
