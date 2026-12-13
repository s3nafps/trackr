package com.trackr.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppStyle { CINEMA, SIGNAL }

val LocalAppStyle = staticCompositionLocalOf { AppStyle.CINEMA }

enum class ThemeMode { DARK, LIGHT, SYSTEM }

internal val DarkScheme = darkColorScheme(
    primary = AccentDark, onPrimary = Color.White,
    primaryContainer = AccentSurfaceDark, onPrimaryContainer = TextDark,
    inversePrimary = AccentLight,
    secondary = TextMutedDark, onSecondary = CanvasDark,
    secondaryContainer = SurfaceOverlayDark, onSecondaryContainer = TextDark,
    tertiary = TextMutedDark, onTertiary = CanvasDark,
    tertiaryContainer = SurfaceOverlayDark, onTertiaryContainer = TextDark,
    error = ErrorDark, onError = Color.White,
    errorContainer = ErrorSurfaceDark, onErrorContainer = Color(0xFFFFD2D4),
    background = CanvasDark, onBackground = TextDark,
    surface = CanvasDark, onSurface = TextDark, onSurfaceVariant = TextMutedDark,
    surfaceVariant = SurfaceOverlayDark, surfaceTint = Color.Transparent, surfaceBright = SurfaceHighDark,
    surfaceContainerLowest = CanvasDark, surfaceContainerLow = SurfaceDark,
    surfaceContainer = SurfaceRaisedDark, surfaceContainerHigh = SurfaceOverlayDark,
    surfaceContainerHighest = SurfaceHighDark,
    outline = BorderDark, outlineVariant = BorderSubtleDark,
    scrim = Color.Black,
)

internal val LightScheme = lightColorScheme(
    primary = AccentLight, onPrimary = Color.White,
    primaryContainer = AccentSurfaceLight, onPrimaryContainer = TextLight,
    inversePrimary = AccentDark,
    secondary = TextMutedLight, onSecondary = Color.White,
    secondaryContainer = SurfaceOverlayLight, onSecondaryContainer = TextLight,
    tertiary = TextMutedLight, onTertiary = Color.White,
    tertiaryContainer = SurfaceOverlayLight, onTertiaryContainer = TextLight,
    error = ErrorLight, onError = Color.White,
    errorContainer = ErrorSurfaceLight, onErrorContainer = ErrorLight,
    background = CanvasLight, onBackground = TextLight,
    surface = CanvasLight, onSurface = TextLight, onSurfaceVariant = TextMutedLight,
    surfaceVariant = SurfaceOverlayLight, surfaceTint = Color.Transparent, surfaceBright = SurfaceLight,
    surfaceContainerLowest = SurfaceLight, surfaceContainerLow = SurfaceRaisedLight,
    surfaceContainer = SurfaceRaisedLight, surfaceContainerHigh = SurfaceOverlayLight,
    surfaceContainerHighest = SurfaceHighLight,
    outline = BorderLight, outlineVariant = BorderSubtleLight,
    scrim = Color.Black,
)

/**
 * Always the Trackr schemes. Android 12+ wallpaper / Material You dynamic color is not applied,
 * including when the system appearance is followed.
 */
@Composable
fun TrackrTheme(
    mode: ThemeMode = ThemeMode.DARK,
    style: AppStyle = AppStyle.CINEMA,
    design: Personalization = Personalization(),
    update: (Personalization) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val signal = style == AppStyle.SIGNAL
    var scheme = when {
        signal && dark -> SignalDark
        signal -> SignalLight
        dark -> CinemaDark
        else -> CinemaLight
    }
    if (signal && design.accent != Accent.Lime) {
        val a = design.accent
        scheme = scheme.copy(
            primary = if (dark) a.bright else a.deep,
            primaryContainer = if (dark) androidx.compose.ui.graphics.lerp(Color.Black, a.deep, 0.54f) else a.bright,
            onPrimaryContainer = if (dark) a.bright else Color.Black,
        )
    }
    if (dark && design.black) scheme = scheme.copy(background = Color.Black, surface = Color.Black)
    CompositionLocalProvider(LocalAppStyle provides style, LocalDesign provides design, LocalUpdateDesign provides update) {
        MaterialTheme(
            colorScheme = scheme,
            typography = if (signal) SignalTypography else TrackrTypography,
            shapes = if (signal) SignalShapes else TrackrShapes,
            content = content,
        )
    }
}

private val CinemaDark = DarkScheme.copy(
    background = Color(0xFF0D1013), surface = Color(0xFF0D1013),
    primary = Color(0xFFFFC89A), onPrimary = Color(0xFF251508),
    primaryContainer = Color(0xFF483225), onPrimaryContainer = Color(0xFFFFE8D6),
    surfaceContainer = Color(0xFF191D22), surfaceContainerHigh = Color(0xFF23272C),
    onSurfaceVariant = Color(0xFFB9B9BE), outline = Color(0xFF373B40),
)
private val CinemaLight = LightScheme.copy(
    background = Color(0xFFFFFAF5), surface = Color(0xFFFFFAF5),
    primary = Color(0xFF923F12), primaryContainer = Color(0xFFFFE0C6),
    surfaceContainer = Color(0xFFFFF2E7), surfaceContainerHigh = Color(0xFFF5E6D9),
    onSurfaceVariant = Color(0xFF66564C),
)
private val SignalDark = DarkScheme.copy(
    background = Color(0xFF16161B), surface = Color(0xFF16161B),
    primary = Color(0xFFE2FB58), onPrimary = Color(0xFF17181B),
    primaryContainer = Color(0xFF343D13), onPrimaryContainer = Color(0xFFE2FB58),
    surfaceContainer = Color(0xFF202026), surfaceContainerHigh = Color(0xFF2B2B34),
    onSurfaceVariant = Color(0xFFBCBCC7), outline = Color(0xFF42424D),
)
private val SignalLight = LightScheme.copy(
    background = Color(0xFFF8F8F0), surface = Color(0xFFF8F8F0),
    primary = Color(0xFF485900), primaryContainer = Color(0xFFE2FB58),
    onPrimaryContainer = Color(0xFF17181B), surfaceContainerHigh = Color(0xFFE7E9D9),
    onSurfaceVariant = Color(0xFF565852),
)
