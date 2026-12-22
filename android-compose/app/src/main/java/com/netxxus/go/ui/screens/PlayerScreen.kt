package com.netxxus.go.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.PlaybackSession
import com.netxxus.go.model.StreamingQuality
import kotlinx.coroutines.delay

/**
 * Caparazón de reproductor listo para integrar con Media3 / ExoPlayer (AndroidView + PlayerView).
 */
@Composable
fun PlayerScreen(
    session: PlaybackSession,
    channels: List<LiveChannel>,
    defaultQuality: StreamingQuality,
    onClose: (Int) -> Unit,
    onOpenCast: () -> Unit,
    onSwitchChannel: (LiveChannel) -> Unit,
) {
    var playing by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var progressSec by remember(session) { mutableIntStateOf(session.initialProgressSec) }
    var quality by remember { mutableStateOf(defaultQuality) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showChannels by remember { mutableStateOf(false) }

    LaunchedEffect(playing, session) {
        while (playing && !session.isLive) {
            delay(1000L)
            progressSec = (progressSec + 1).coerceAtMost(session.durationSec)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(session.gradientColors))
            .safeDrawingPadding(),
    ) {
        // TODO: Insertar aquí AndroidView(factory = { PlayerView(it) }) conectado a ExoPlayer

        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))

        // Barra superior
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onClose(progressSec) },
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.45f), contentColor = Color.White),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir")
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(session.title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${session.subtitle} · ${quality.label}", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium)
            }
            if (!locked) {
                if (session.isLive) {
                    IconButton(onClick = { showChannels = !showChannels }) {
                        Icon(Icons.Filled.LiveTv, contentDescription = "Canales", tint = Color.White)
                    }
                }
                IconButton(onClick = onOpenCast) {
                    Icon(Icons.Filled.Cast, contentDescription = "Cast", tint = Color.White)
                }
                Box {
                    IconButton(onClick = { showQualityMenu = true }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Calidad", tint = Color.White)
                    }
                    DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                        StreamingQuality.entries.forEach { q ->
                            DropdownMenuItem(
                                text = { Text(q.label) },
                                onClick = {
                                    quality = q
                                    showQualityMenu = false
                                },
                            )
                        }
                    }
                }
            }
        }

        // Controles centrales
        if (!locked) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!session.isLive) {
                    IconButton(onClick = { progressSec = (progressSec - 10).coerceAtLeast(0) }) {
                        Icon(Icons.Filled.Replay10, contentDescription = "-10s", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { playing = !playing },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playing) "Pausar" else "Reproducir",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(40.dp),
                    )
                }
                if (!session.isLive) {
                    IconButton(onClick = { progressSec = (progressSec + 10).coerceAtMost(session.durationSec) }) {
                        Icon(Icons.Filled.Forward10, contentDescription = "+10s", tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
            }
        } else {
            FilledTonalButton(
                onClick = { locked = false },
                modifier = Modifier.align(Alignment.Center),
            ) {
                Icon(Icons.Filled.LockOpen, null)
                Spacer(Modifier.width(8.dp))
                Text("Desbloquear controles")
            }
        }

        // Barra inferior (scrubber + bloqueo)
        if (!locked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                if (session.isLive) {
                    Text("EN VIVO · Listo para ExoPlayer / Media3", color = Color(0xFFFF6B6B), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                } else {
                    Slider(
                        value = progressSec.toFloat(),
                        onValueChange = { progressSec = it.toInt() },
                        valueRange = 0f..session.durationSec.toFloat().coerceAtLeast(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = { locked = true }) {
                        Icon(Icons.Filled.Lock, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bloquear", color = Color.White)
                    }
                }
            }
        }

        if (showChannels && session.isLive) {
            Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(260.dp)
                    .padding(vertical = 72.dp, horizontal = 12.dp),
                shape = MaterialTheme.shapes.large,
                color = Color(0xE6181C20),
            ) {
                LazyColumn(contentPadding = PaddingValues(12.dp)) {
                    items(channels) { ch ->
                        ListItem(
                            headlineContent = { Text(ch.name, color = Color.White) },
                            supportingContent = { Text("Canal ${ch.number}", color = Color.White.copy(alpha = 0.65f)) },
                            modifier = Modifier.clickable {
                                onSwitchChannel(ch)
                                showChannels = false
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }
        }
    }
}
