package com.netxxus.go.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.InterfaceMode
import com.netxxus.go.ui.theme.DynamicPaletteId
import com.netxxus.go.ui.theme.ThemeMode

/**
 * Solo ajustes reales: InterfaceMode (DeviceModeManager), apariencia Material You y recarga manual.
 */
@Composable
fun SettingsScreen(
    interfaceMode: InterfaceMode,
    themeMode: ThemeMode,
    paletteId: DynamicPaletteId,
    useSystemDynamicColor: Boolean,
    expressiveMotion: Boolean,
    onSetInterfaceMode: (InterfaceMode) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPalette: (DynamicPaletteId) -> Unit,
    onSetUseSystemDynamicColor: (Boolean) -> Unit,
    onSetExpressiveMotion: (Boolean) -> Unit,
    onRefreshAll: () -> Unit,
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsCard(Icons.Outlined.Devices, "Modo de interfaz") {
                Text(
                    "Se guarda automáticamente en DeviceModeManager para elegir entre Celular y Android TV.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InterfaceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = interfaceMode == mode,
                            onClick = { onSetInterfaceMode(mode) },
                            label = { Text(mode.title, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(Icons.Outlined.Palette, "Apariencia y Material You") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SettingsSwitchRow(
                    title = "Color dinámico (Android 12+)",
                    subtitle = if (supportsDynamicColor) {
                        "Usa los colores del fondo de pantalla del sistema."
                    } else {
                        "Requiere Android 12 o superior; se aplica la paleta elegida."
                    },
                    checked = useSystemDynamicColor && supportsDynamicColor,
                    enabled = supportsDynamicColor,
                    onCheckedChange = onSetUseSystemDynamicColor,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DynamicPaletteId.entries.forEach { pal ->
                        val active = paletteId == pal && !(useSystemDynamicColor && supportsDynamicColor)
                        var focused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pal.swatch)
                                .border(
                                    width = if (focused || active) 3.dp else 0.dp,
                                    color = when {
                                        focused -> Color.White
                                        active -> MaterialTheme.colorScheme.onSurface
                                        else -> Color.Transparent
                                    },
                                    shape = CircleShape,
                                )
                                .onFocusChanged { focused = it.isFocused }
                                .clickable { onSetPalette(pal) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Icon(Icons.Filled.Check, pal.title, tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                SettingsSwitchRow(
                    title = "Material 3 Expressive",
                    subtitle = "Activa MotionScheme.expressive() y bordes redondeados amplios.",
                    checked = expressiveMotion,
                    onCheckedChange = onSetExpressiveMotion,
                )
            }
        }

        item {
            SettingsCard(Icons.Outlined.Refresh, "Contenido") {
                FilledTonalButton(onClick = onRefreshAll) {
                    Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Actualizar catálogo y canales")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(icon: ImageVector, title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}
