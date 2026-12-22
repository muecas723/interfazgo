package com.netxxus.go.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.netxxus.go.data.NetxxusSeedData
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.MediaItem
import com.netxxus.go.model.Profile
import com.netxxus.go.model.TvNavTab
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.components.ProfileAvatarBadge
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Fondo sutil estilo Android TV con resplandor esmeralda superior inspirado en las capturas.
 */
@Composable
fun TvAmbientBackground(content: @Composable BoxScope.() -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(primaryGlow, Color.Transparent),
                    radius = 900f,
                )
            ),
        content = content,
    )
}

/**
 * Modificador reutilizable para tarjetas y botones navegables con control remoto D-pad en TV.
 * Aplica escala animada, elevación zIndex y borde blanco nítido al recibir foco.
 */
@Composable
fun Modifier.tvFocusHighlight(
    shape: Shape = RoundedCornerShape(14.dp),
    focusedScale: Float = 1.06f,
    focusedBorderColor: Color = Color.White,
    unfocusedBorderColor: Color = Color.White.copy(alpha = 0.12f),
    borderWidth: Dp = 2.5.dp,
    onClick: () -> Unit,
): Modifier {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        label = "tv_focus_scale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) focusedBorderColor else unfocusedBorderColor,
        label = "tv_focus_border",
    )

    return this
        .zIndex(if (isFocused) 10f else 0f)
        .scale(scale)
        .clip(shape)
        .border(
            width = if (isFocused) borderWidth else 1.dp,
            color = borderColor,
            shape = shape,
        )
        .onFocusChanged { isFocused = it.isFocused }
        .focusable()
        .clickable(onClick = onClick)
}

/**
 * Reloj en tiempo real para la esquina superior derecha del modo TV.
 */
@Composable
fun TvLiveClock(modifier: Modifier = Modifier) {
    var timeText by remember { mutableStateOf(formatNow()) }
    LaunchedEffect(Unit) {
        while (true) {
            timeText = formatNow()
            delay(15_000L)
        }
    }
    Text(
        text = timeText,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.88f),
        modifier = modifier,
    )
}

private fun formatNow(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

/**
 * Barra superior flotante horizontal de Netxxus Go en modo TV:
 * Izquierda: Logo Netxxus Go
 * Centro: Cápsula translúcida (Inicio · Mi Netxxus · Buscar)
 * Derecha: Ajustes + Avatar del perfil + Reloj
 */
@Composable
fun TvTopBar(
    activeTab: TvNavTab,
    isGuideOpen: Boolean,
    isSettingsOpen: Boolean,
    activeProfile: Profile,
    onSelectTab: (TvNavTab) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfiles: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Logo Netxxus Go
        NetxxusMark(
            size = 28.dp,
            showWordmark = true,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectTab(TvNavTab.HOME) }
                .padding(4.dp),
        )

        // Cápsula flotante central (Inicio | Mi Netxxus | Buscar)
        Surface(
            shape = CircleShape,
            color = Color(0xCC121917),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvNavTab.entries.forEach { tab ->
                    val selected = !isGuideOpen && !isSettingsOpen && activeTab == tab
                    var focused by remember { mutableStateOf(false) }
                    val bg by animateColorAsState(
                        targetValue = when {
                            focused -> Color.White
                            selected -> Color.White.copy(alpha = 0.18f)
                            else -> Color.Transparent
                        },
                        label = "tv_nav_pill_bg",
                    )
                    val fg by animateColorAsState(
                        targetValue = when {
                            focused -> Color(0xFF06110D)
                            selected -> Color.White
                            else -> Color.White.copy(alpha = 0.72f)
                        },
                        label = "tv_nav_pill_fg",
                    )

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .onFocusChanged { focused = it.isFocused }
                            .focusable()
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = when (tab) {
                                TvNavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                TvNavTab.MY_NETXXUS -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
                                TvNavTab.SEARCH -> Icons.Outlined.Search
                            },
                            contentDescription = tab.label,
                            tint = fg,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = tab.label,
                            color = fg,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Derecha: Ajustes, avatar de perfil y reloj en vivo
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            var settingsFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            settingsFocused -> Color.White
                            isSettingsOpen -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                    )
                    .onFocusChanged { settingsFocused = it.isFocused }
                    .focusable()
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Ajustes",
                    tint = if (settingsFocused) Color.Black else Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier.tvFocusHighlight(
                    shape = CircleShape,
                    focusedScale = 1.12f,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    onClick = onOpenProfiles,
                )
            ) {
                ProfileAvatarBadge(
                    name = activeProfile.name,
                    bgColor = activeProfile.avatarBg,
                    size = 38.dp,
                )
            }

            TvLiveClock()
        }
    }
}

/**
 * Tarjeta especial "Guía de TV" integrada dentro de la fila de Canales en vivo.
 */
@Composable
fun TvGuideShortcutCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(220.dp)
            .height(124.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.07f,
                unfocusedBorderColor = Color(0xFF7B61FF).copy(alpha = 0.5f),
                onClick = onClick,
            )
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF282061), Color(0xFF141736), Color(0xFF0E2A3A))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.LiveTv,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
            Text(
                text = "Guía de TV",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

/**
 * Tarjeta horizontal 16:9 de canal en vivo (con badge rojo "EN VIVO" opcional para Deportes).
 */
@Composable
fun TvLiveChannelCard(
    channel: LiveChannel,
    showLiveBadge: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = channel.programs.firstOrNull {
        NetxxusSeedData.NOW_MINUTES in it.startMinutes until it.endMinutes
    } ?: channel.programs.first()
    val span = (current.endMinutes - current.startMinutes).coerceAtLeast(1)
    val progress = ((NetxxusSeedData.NOW_MINUTES - current.startMinutes).toFloat() / span).coerceIn(0.1f, 1f)

    Box(
        modifier = modifier
            .width(236.dp)
            .height(132.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.07f,
                onClick = onClick,
            )
            .background(
                Brush.linearGradient(
                    listOf(channel.surfaceTint, channel.accentColor.copy(alpha = 0.4f))
                )
            ),
    ) {
        // Marca del canal
        Text(
            text = channel.shortMark,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
            color = channel.accentColor,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 14.dp),
        )

        // Gradiente inferior para legibilidad
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        startY = 40f,
                    )
                )
        )

        // Número de canal arriba a la izquierda
        Text(
            text = channel.number,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )

        // Punto verde arriba a la derecha (favorito/en emisión)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )

        // Contenido inferior
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (showLiveBadge) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFE11D48))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "EN VIVO",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 0.6.sp,
                    )
                }
            }
            Text(
                text = current.title,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = channel.name,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
            )
        }

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.White.copy(alpha = 0.22f),
        )
    }
}

/**
 * Tile cuadrado de canal favorito con el punto esmeralda en la esquina superior derecha
 * (inspirado en la pantalla "Mi Netxxus" de TV).
 */
@Composable
fun TvFavoriteChannelTile(
    channel: LiveChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(width = 164.dp, height = 112.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(16.dp),
                focusedScale = 1.08f,
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                onClick = onClick,
            )
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF14211E), channel.surfaceTint)
                )
            ),
    ) {
        // Indicador circular superior derecho
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = channel.shortMark,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = channel.accentColor,
            )
            Text(
                text = channel.name,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Tarjeta horizontal 16:9 para películas, series y "Continuar viendo" en TV.
 */
@Composable
fun TvLandscapeMediaCard(
    item: MediaItem,
    onClick: () -> Unit,
    progressFraction: Float? = null,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .width(248.dp)
            .height(140.dp)
            .tvFocusHighlight(
                shape = RoundedCornerShape(14.dp),
                focusedScale = 1.07f,
                onClick = onClick,
            )
            .background(Brush.linearGradient(item.posterColors)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                        startY = 30f,
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleOverride ?: "${item.genres.firstOrNull().orEmpty()} · ${item.year}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
        if (progressFraction != null) {
            LinearProgressIndicator(
                progress = { progressFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(4.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.25f),
            )
        }
    }
}
