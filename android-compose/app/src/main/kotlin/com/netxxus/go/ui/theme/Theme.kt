package com.netxxus.go.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class ThemeMode(val label: String) {
    DARK("Oscuro"),
    LIGHT("Claro"),
    SYSTEM("Sistema"),
}

enum class DynamicPaletteId(val title: String, val swatch: Color) {
    ESMERALDA("Esmeralda Netxxus", Color(0xFF17D496)),
    ZAFIRO("Zafiro Nocturno", Color(0xFF6CB0FF)),
    AMBAR("Ámbar Solar", Color(0xFFF5B942)),
    CORAL("Coral Expresivo", Color(0xFFFF8C75)),
    VIOLETA("Violeta Estudio", Color(0xFFBAA3FF)),
}

private data class DarkPaletteTokens(
    val primary: Color,
    val onPrimary: Color,
    val container: Color,
    val onContainer: Color,
    val tertiary: Color,
)

private data class LightPaletteTokens(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
    val tertiary: Color,
)

private fun buildDarkScheme(palette: DynamicPaletteId): ColorScheme {
    val t = when (palette) {
        DynamicPaletteId.ESMERALDA -> DarkPaletteTokens(EmeraldPrimaryDark, EmeraldOnPrimaryDark, EmeraldContainerDark, EmeraldOnContainerDark, EmeraldTertiaryDark)
        DynamicPaletteId.ZAFIRO -> DarkPaletteTokens(SapphirePrimaryDark, SapphireOnPrimaryDark, SapphireContainerDark, Color(0xFFCFE5FF), Color(0xFFC4B0FF))
        DynamicPaletteId.AMBAR -> DarkPaletteTokens(AmberPrimaryDark, AmberOnPrimaryDark, AmberContainerDark, Color(0xFFFFE0A3), Color(0xFF5FD6CF))
        DynamicPaletteId.CORAL -> DarkPaletteTokens(CoralPrimaryDark, CoralOnPrimaryDark, CoralContainerDark, Color(0xFFFFD8CF), Color(0xFF96BAFF))
        DynamicPaletteId.VIOLETA -> DarkPaletteTokens(VioletPrimaryDark, VioletOnPrimaryDark, VioletContainerDark, Color(0xFFE4DAFF), Color(0xFF5FD6B9))
    }
    return darkColorScheme(
        primary = t.primary,
        onPrimary = t.onPrimary,
        primaryContainer = t.container,
        onPrimaryContainer = t.onContainer,
        secondaryContainer = t.container.copy(alpha = 0.72f),
        onSecondaryContainer = t.onContainer,
        tertiary = t.tertiary,
        background = DarkSurface,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceContainerHigh,
        onSurfaceVariant = DarkOnSurfaceVariant,
        surfaceContainerLow = DarkSurfaceContainerLow,
        surfaceContainer = DarkSurfaceContainer,
        surfaceContainerHigh = DarkSurfaceContainerHigh,
        surfaceContainerHighest = DarkSurfaceContainerHighest,
        outlineVariant = DarkOutlineVariant,
    )
}

private fun buildLightScheme(palette: DynamicPaletteId): ColorScheme {
    val t = when (palette) {
        DynamicPaletteId.ESMERALDA -> LightPaletteTokens(EmeraldPrimaryLight, EmeraldContainerLight, EmeraldOnContainerLight, EmeraldTertiaryLight)
        DynamicPaletteId.ZAFIRO -> LightPaletteTokens(SapphirePrimaryLight, SapphireContainerLight, Color(0xFF001C3B), Color(0xFF7551C2))
        DynamicPaletteId.AMBAR -> LightPaletteTokens(AmberPrimaryLight, AmberContainerLight, Color(0xFF331E00), Color(0xFF0B7A75))
        DynamicPaletteId.CORAL -> LightPaletteTokens(CoralPrimaryLight, CoralContainerLight, Color(0xFF3D0900), Color(0xFF3F6BC2))
        DynamicPaletteId.VIOLETA -> LightPaletteTokens(VioletPrimaryLight, VioletContainerLight, Color(0xFF1F0A52), Color(0xFF00826B))
    }
    return lightColorScheme(
        primary = t.primary,
        onPrimary = Color.White,
        primaryContainer = t.container,
        onPrimaryContainer = t.onContainer,
        secondaryContainer = t.container.copy(alpha = 0.65f),
        onSecondaryContainer = t.onContainer,
        tertiary = t.tertiary,
        background = LightSurface,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceContainerHigh,
        onSurfaceVariant = LightOnSurfaceVariant,
        surfaceContainerLow = LightSurfaceContainerLow,
        surfaceContainer = LightSurfaceContainer,
        surfaceContainerHigh = LightSurfaceContainerHigh,
        surfaceContainerHighest = LightSurfaceContainerHighest,
        outlineVariant = LightOutlineVariant,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NetxxusGoTheme(
    darkTheme: Boolean = true,
    paletteId: DynamicPaletteId = DynamicPaletteId.ESMERALDA,
    useSystemDynamicColor: Boolean = true,
    expressiveMotion: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = remember(darkTheme, paletteId, useSystemDynamicColor, context) {
        when {
            useSystemDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> buildDarkScheme(paletteId)
            else -> buildLightScheme(paletteId)
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NetxxusTypography,
        shapes = if (expressiveMotion) ExpressiveShapes else StandardShapes,
        motionScheme = if (expressiveMotion) MotionScheme.expressive() else MotionScheme.standard(),
        content = content,
    )
}
