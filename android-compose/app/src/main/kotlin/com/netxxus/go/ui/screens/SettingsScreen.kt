package com.netxxus.go.ui.screens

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SettingsCard(Icons.Outlined.Devices, "Modo de interfaz") {
                Text(
                    "Persiste en DeviceModeManager (netxxus_preferences / interface_mode).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    InterfaceMode.entries.forEach { mode ->
                        val cleanLabel = when (mode) {
                            InterfaceMode.AUTO -> "Automático"
                            InterfaceMode.TV -> "Android TV"
                            InterfaceMode.MOBILE -> "Celular"
                        }
                        FilterChip(
                            selected = interfaceMode == mode,
                            onClick = { onSetInterfaceMode(mode) },
                            label = { Text(cleanLabel, maxLines = 1) },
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
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SettingsSwitchRow(
                    title = "Color dinámico (Android 12+)",
                    subtitle = "Usa los colores del fondo de pantalla del sistema.",
                    checked = useSystemDynamicColor,
                    onCheckedChange = onSetUseSystemDynamicColor,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DynamicPaletteId.entries.forEach { pal ->
                        val active = paletteId == pal
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(pal.swatch)
                                .border(if (active) 3.dp else 0.dp, if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent, CircleShape)
                                .clickable { onSetPalette(pal) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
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
private fun SettingsSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
