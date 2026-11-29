package com.honesty.docs.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.honesty.docs.R

/** The document colors: the page is paper, the text is ink. */
@Immutable
data class PageColors(
    val paper: Color,
    val ink: Color,
    val inkSoft: Color,
    val rule: Color,
    val margin: Color,
)

val LightPage = PageColors(
    paper = Color(0xFFFDFBF7),
    ink = Color(0xFF1B1B1F),
    inkSoft = Color(0xFF55555C),
    rule = Color(0xFFE4DED2),
    margin = Color(0xFFEFEAE1),
)

val SepiaPage = PageColors(
    paper = Color(0xFFF6ECD8),
    ink = Color(0xFF3B3020),
    inkSoft = Color(0xFF6B5C42),
    rule = Color(0xFFE2D3B6),
    margin = Color(0xFFEDE0C6),
)

val DarkPage = PageColors(
    paper = Color(0xFF15171A),
    ink = Color(0xFFE6E3DC),
    inkSoft = Color(0xFFA9A69E),
    rule = Color(0xFF2C3035),
    margin = Color(0xFF1D2024),
)

/** Warm, paper-led light palette; deep green brand. */
private val LightScheme = lightColorScheme(
    primary = Color(0xFF1E4D42),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E9E2),
    onPrimaryContainer = Color(0xFF0A2A23),
    secondary = Color(0xFF7A5A2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3E4CC),
    onSecondaryContainer = Color(0xFF3A2A12),
    tertiary = Color(0xFF4C5D8A),
    background = Color(0xFFF6F3EC),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFFDFBF7),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFEDE8DE),
    onSurfaceVariant = Color(0xFF55555C),
    outline = Color(0xFFB9B2A4),
    outlineVariant = Color(0xFFE4DED2),
    error = Color(0xFF9C2B2B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F6F0),
    surfaceContainer = Color(0xFFF3EFE7),
    surfaceContainerHigh = Color(0xFFEDE8DE),
    surfaceContainerHighest = Color(0xFFE6E1D6),
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF8FCFBC),
    onPrimary = Color(0xFF0A2A23),
    primaryContainer = Color(0xFF23473D),
    onPrimaryContainer = Color(0xFFD6E9E2),
    secondary = Color(0xFFDCC49A),
    onSecondary = Color(0xFF3A2A12),
    secondaryContainer = Color(0xFF4A3A20),
    onSecondaryContainer = Color(0xFFF3E4CC),
    tertiary = Color(0xFFAEBBDD),
    background = Color(0xFF121417),
    onBackground = Color(0xFFE6E3DC),
    surface = Color(0xFF15171A),
    onSurface = Color(0xFFE6E3DC),
    surfaceVariant = Color(0xFF2C3035),
    onSurfaceVariant = Color(0xFFA9A69E),
    outline = Color(0xFF5D6268),
    outlineVariant = Color(0xFF2C3035),
    error = Color(0xFFE39A9A),
    surfaceContainerLowest = Color(0xFF0E1013),
    surfaceContainerLow = Color(0xFF15171A),
    surfaceContainer = Color(0xFF1A1D21),
    surfaceContainerHigh = Color(0xFF20242A),
    surfaceContainerHighest = Color(0xFF272B31),
)

/** Serif for reading and writing; sans for the chrome. */
val SerifFamily = FontFamily(
    Font(R.font.source_serif_regular, FontWeight.Normal),
    Font(R.font.source_serif_italic, FontWeight.Normal, androidx.compose.ui.text.font.FontStyle.Italic),
    Font(R.font.source_serif_bold, FontWeight.Bold),
    Font(R.font.source_serif_bold_italic, FontWeight.Bold, androidx.compose.ui.text.font.FontStyle.Italic),
)

val SansFamily = FontFamily(
    Font(R.font.source_sans_regular, FontWeight.Normal),
    Font(R.font.source_sans_semibold, FontWeight.SemiBold),
    Font(R.font.source_sans_bold, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

val MonoFamily = FontFamily(Font(R.font.jetbrains_mono_regular, FontWeight.Normal))

/** The reader's text-size scale (a multiple applied to document font sizes). */
val LocalTextScale = staticCompositionLocalOf { 1.0f }

/** Which page palette the editor draws with (System / Light / Sepia / Dark). */
val LocalPageColors = staticCompositionLocalOf { LightPage }

@Immutable
data class EditorMetrics(
    /** Horizontal padding of the text column, in dp. */
    val padding: Int = 20,
    /** Line height multiple. */
    val lineSpacing: Float = 1.25f,
)

val LocalEditorMetrics = staticCompositionLocalOf { EditorMetrics() }

val Serif = SerifFamily

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = SerifFamily, fontSize = 32.sp, lineHeight = 38.sp),
    headlineLarge = TextStyle(fontFamily = SerifFamily, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = SerifFamily, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = SerifFamily, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = SansFamily, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontFamily = SansFamily, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontFamily = SansFamily, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = SansFamily, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontFamily = SansFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontFamily = SansFamily, fontSize = 11.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun HonestyTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = AppTypography,
        content = content,
    )
}

/** The page palette for a theme choice name ("system", "light", "sepia", "dark"). */
fun pageColorsFor(choice: String, systemDark: Boolean): PageColors = when (choice) {
    "light" -> LightPage
    "sepia" -> SepiaPage
    "dark" -> DarkPage
    else -> if (systemDark) DarkPage else LightPage
}

/** Gutter padding used by screens. */
val ScreenPadding = 20.dp
