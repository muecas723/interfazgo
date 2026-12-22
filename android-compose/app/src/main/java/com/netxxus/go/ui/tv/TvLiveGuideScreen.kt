package com.netxxus.go.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netxxus.go.data.NetxxusSeedData
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.ProgramItem

/**
 * Guía de TV horizontal (EPG 10-foot) navegable con control remoto D-pad.
 */
@Composable
fun TvLiveGuideScreen(
    channels: List<LiveChannel>,
    favoriteChannelIds: Set<String>,
    onPlayChannel: (LiveChannel) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRecordProgram: (LiveChannel, ProgramItem) -> Unit,
) {
    var selectedChannelId by remember(channels) { mutableStateOf(channels.firstOrNull()?.id) }
    val selectedChannel = channels.firstOrNull { it.id == selectedChannelId } ?: channels.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Panel superior de vista previa del canal seleccionado
        if (selectedChannel != null) {
            val current = selectedChannel.programs.firstOrNull {
                NetxxusSeedData.NOW_MINUTES in it.startMinutes until it.endMinutes
            } ?: selectedChannel.programs.first()

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = selectedChannel.surfaceTint.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, selectedChannel.accentColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "CANAL ${selectedChannel.number} · ${selectedChannel.name} · ${current.timeLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = selectedChannel.accentColor,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                        )
                        Text(
                            text = current.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 2,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { onPlayChannel(selectedChannel) }) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ver ahora")
                        }
                        FilledTonalButton(onClick = { onRecordProgram(selectedChannel, current) }) {
                            Icon(Icons.Filled.FiberManualRecord, null, tint = Color(0xFFEF4444), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Grabar")
                        }
                        IconButton(onClick = { onToggleFavorite(selectedChannel.id) }) {
                            Icon(
                                if (selectedChannel.id in favoriteChannelIds) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "Favorito",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }

        // Filas horizontales de la guía EPG
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            items(channels, key = { it.id }) { channel ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Celda fija de canal a la izquierda
                    Box(
                        modifier = Modifier
                            .width(180.dp)
                            .height(74.dp)
                            .tvFocusHighlight(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = 1.04f,
                                unfocusedBorderColor = if (channel.id == selectedChannelId) channel.accentColor else Color.White.copy(alpha = 0.14f),
                                onClick = {
                                    selectedChannelId = channel.id
                                    onPlayChannel(channel)
                                },
                            )
                            .background(Color(0xFF111916))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Column {
                            Text(
                                text = "${channel.number} · ${channel.shortMark}",
                                style = MaterialTheme.typography.labelLarge,
                                color = channel.accentColor,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = channel.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Bloques de programación
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        channel.programs.forEach { prog ->
                            val isNow = NetxxusSeedData.NOW_MINUTES in prog.startMinutes until prog.endMinutes
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(74.dp)
                                    .tvFocusHighlight(
                                        shape = RoundedCornerShape(12.dp),
                                        focusedScale = 1.03f,
                                        unfocusedBorderColor = if (isNow) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.1f),
                                        onClick = {
                                            selectedChannelId = channel.id
                                            if (isNow) onPlayChannel(channel) else onRecordProgram(channel, prog)
                                        },
                                    )
                                    .background(if (isNow) Color(0xFF142A23) else Color(0xFF0E1412))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        if (isNow) {
                                            Box(
                                                Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(MaterialTheme.colorScheme.primary)
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("AHORA", color = Color.Black, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Text(prog.timeLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                    }
                                    Text(
                                        prog.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
