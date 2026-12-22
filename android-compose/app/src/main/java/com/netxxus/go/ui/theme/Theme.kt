package com.netxxus.go.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.netxxus.go.model.DynamicPaletteId
import com.netxxus.go.model.ThemeMode

private fun buildDarkScheme(palette: DynamicPaletteId): ColorScheme {
    val (primary, onPrimary, container, onContainer, tertiary) = when (palette) {
        DynamicPaletteId.ESMERALDA -> listOf(
            EmeraldPrimaryDark, EmeraldOnPrimaryDark, EmeraldContainerDark, EmeraldOnContainerDark, EmeraldTertiaryDark
        )
        DynamicPaletteId.ZAFIRO -> listOf(
            SapphirePrimaryDark, SapphireOnPrimaryDark, SapphireContainerDark, Color(0xFFCFE5FF), Color(0xFFC4B0FF)
        )
        DynamicPaletteId.AMBAR -> listOf(
            AmberPrimaryDark, AmberOnPrimaryDark, AmberContainerDark, Color(0xFFFFE0A3), Color(0xFF5FD6CF)
        )
        DynamicPaletteId.CORAL -> listOf(
            CoralPrimaryDark, CoralOnPrimaryDark, CoralContainerDark, Color(0xFFFFD8CF), Color(0xFF96BAFF)
        )
        DynamicPaletteId.VIOLETA -> listOf(
            VioletPrimaryDark, VioletOnPrimaryDark, VioletContainerDark, Color(0xFFE4DAFF), Color(0xFF5FD6B9)
        )
    }

    return darkColorScheme(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondaryContainer = container.copy(alpha = 0.7f),
        onSecondaryContainer = onContainer,
        tertiary = tertiary,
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
    val (primary, container, onContainer, tertiary) = when (palette) {
        DynamicPaletteId.ESMERALDA -> listOf(
            EmeraldPrimaryLight, EmeraldContainerLight, EmeraldOnContainerLight, EmeraldTertiaryLight
        )
        DynamicPaletteId.ZAFIRO -> listOf(
            SapphirePrimaryLight, SapphireContainerLight, Color(0xFF001C3B), Color(0xFF7551C2)
        )
        DynamicPaletteId.AMBAR -> listOf(
            AmberPrimaryLight, AmberContainerLight, Color(0xFF331E00), Color(0xFF0B7A75)
        )
        DynamicPaletteId.CORAL -> listOf(
            CoralPrimaryLight, CoralContainerLight, Color(0xFF3D0900), Color(0xFF3F6BC2)
        )
        DynamicPaletteId.VIOLETA -> listOf(
            VioletPrimaryLight, VioletContainerLight, Color(0xFF1F0A52), Color(0xFF00826B)
        )
    }

    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = container,
        onPrimaryContainer = onContainer,
        secondaryContainer = container.copy(alpha = 0.65f),
        onSecondaryContainer = onContainer,
        tertiary = tertiary,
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
    themeMode: ThemeMode = ThemeMode.DARK,
    paletteId: DynamicPaletteId = DynamicPaletteId.ESMERALDA,
    useSystemDynamicColor: Boolean = false,
    expressiveShapes: Boolean = true,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val context = LocalContext.current
    val colorScheme = when {
        // Material You nativo (Android 12+)
        useSystemDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> buildDarkScheme(paletteId)
        else -> buildLightScheme(paletteId)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NetxxusTypography,
        shapes = if (expressiveShapes) ExpressiveShapes else StandardShapes,
        motionScheme = if (expressiveShapes) MotionScheme.expressive() else MotionScheme.standard(),
        content = content,
    )
}
