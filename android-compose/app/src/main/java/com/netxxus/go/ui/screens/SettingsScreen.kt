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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.*
import com.netxxus.go.ui.components.ProfileAvatarBadge

@Composable
fun SettingsScreen(
    settings: AppSettings,
    activeProfile: Profile,
    devices: List<CastDevice>,
    usedDvrGb: Double,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onOpenProfiles: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text("Ajustes de Netxxus Go", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Personalizá Material You, reproducción, perfiles y dispositivos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Modo de interfaz: Celular (Vertical) vs TV (Horizontal)
        item {
            SettingsCard(Icons.Outlined.Devices, "Modo de interfaz (Celular / TV)") {
                Text(
                    "Automático detecta si estás en un celular/tablet o en Android TV / Google TV. También podés forzar el modo para probar ambas interfaces.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AppUiMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.uiMode == mode,
                            onClick = { onUpdateSettings { it.copy(uiMode = mode) } },
                            label = { Text(mode.label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Apariencia y Material You (Dynamic Color)
        item {
            SettingsCard(Icons.Outlined.Palette, "Apariencia y Material You") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                SettingsSwitchRow(
                    title = "Usar color dinámico del sistema (Android 12+)",
                    subtitle = "Extrae los colores automáticamente del wallpaper.",
                    checked = settings.useSystemDynamicColor,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(useSystemDynamicColor = v) } },
                )

                Text("Paletas de respaldo Material You", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DynamicPaletteId.entries.forEach { palette ->
                        val active = settings.dynamicPalette == palette
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(palette.swatch)
                                .border(
                                    width = if (active) 3.dp else 0.dp,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable {
                                    onUpdateSettings { it.copy(dynamicPalette = palette, useSystemDynamicColor = false) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Icon(Icons.Filled.Check, null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                SettingsSwitchRow(
                    title = "Formas Material 3 Expressive",
                    subtitle = "Bordes redondeados amplios y énfasis visual moderno.",
                    checked = settings.expressiveMotion,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(expressiveMotion = v) } },
                )
            }
        }

        // Perfiles y control parental
        item {
            SettingsCard(Icons.Outlined.Shield, "Perfiles y control parental") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ProfileAvatarBadge(activeProfile.name, activeProfile.avatarBg, size = 40.dp)
                        Column {
                            Text("Perfil activo: ${activeProfile.name}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (activeProfile.isKids) "Modo Kids activo" else "Máx. ${activeProfile.maxRating.label}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    FilledTonalButton(onClick = onOpenProfiles) { Text("Gestionar") }
                }

                SettingsSwitchRow(
                    title = "Exigir PIN para contenido 18+",
                    subtitle = "PIN actual configurado (${settings.parentalPin.length} dígitos).",
                    checked = settings.requirePinForAdult,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(requirePinForAdult = v) } },
                )
            }
        }

        // Reproducción y Cloud DVR
        item {
            SettingsCard(Icons.Outlined.Tune, "Reproducción y calidad") {
                SettingsSwitchRow(
                    title = "Reproducir siguiente episodio",
                    subtitle = "Inicia el próximo capítulo automáticamente.",
                    checked = settings.autoplayNext,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoplayNext = v) } },
                )
                SettingsSwitchRow(
                    title = "Saltar introducciones",
                    subtitle = "Disponible en series y documentales compatibles.",
                    checked = settings.skipIntro,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(skipIntro = v) } },
                )
                SettingsSwitchRow(
                    title = "Descargar solo con Wi-Fi",
                    subtitle = "Ahorra datos móviles en descargas offline.",
                    checked = settings.wifiOnlyDownloads,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(wifiOnlyDownloads = v) } },
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Cloud DVR: ${"%.1f".format(usedDvrGb)} GB / 50 GB usados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(
                        progress = { (usedDvrGb / 50.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                    )
                }
            }
        }

        // Dispositivos vinculados
        item {
            SettingsCard(Icons.Outlined.Cast, "Dispositivos vinculados") {
                devices.forEach { dev ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(dev.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${dev.room} · ${if (dev.available) "Disponible" else "Desconectado"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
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
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
