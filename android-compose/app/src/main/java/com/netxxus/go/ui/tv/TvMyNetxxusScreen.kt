package com.netxxus.go.ui.tv

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.MediaItem
import com.netxxus.go.model.RecordingStatus
import com.netxxus.go.ui.NetxxusUiState

/**
 * Pantalla horizontal "Mi Netxxus" para Android TV:
 * - Canales favoritos (tiles con punto esmeralda superior derecho)
 * - Continuar viendo (tarjetas 16:9 con barra de progreso)
 * - Mi lista y Grabaciones Cloud DVR
 */
@Composable
fun TvMyNetxxusScreen(
    state: NetxxusUiState,
    onPlayChannel: (LiveChannel) -> Unit,
    onPlayMedia: (MediaItem, Int) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onDeleteRecording: (String) -> Unit,
) {
    val favoriteChannels = state.visibleChannels.filter { it.id in state.favoriteChannelIds }
        .ifEmpty { state.visibleChannels.take(5) }
    val myListItems = state.visibleMedia.filter { it.id in state.myListIds }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        // Canales favoritos (como en la captura de TV)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Canales favoritos",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 40.dp),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(favoriteChannels, key = { it.id }) { ch ->
                        TvFavoriteChannelTile(
                            channel = ch,
                            onClick = { onPlayChannel(ch) },
                        )
                    }
                }
            }
        }

        // Continuar viendo (tarjetas panorámicas 16:9 con barra inferior)
        if (state.continueWatching.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Continuar viendo",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 40.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.continueWatching, key = { it.mediaId }) { entry ->
                            val item = state.visibleMedia.firstOrNull { it.id == entry.mediaId } ?: return@items
                            val frac = entry.progressSec.toFloat() / item.durationSec.coerceAtLeast(1)
                            TvLandscapeMediaCard(
                                item = item,
                                progressFraction = frac,
                                subtitleOverride = entry.episodeLabel ?: "Continuar",
                                onClick = { onPlayMedia(item, entry.progressSec) },
                            )
                        }
                    }
                }
            }
        }

        // Mi lista guardada
        if (myListItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Mi lista",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 40.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(myListItems, key = { it.id }) { item ->
                            TvLandscapeMediaCard(
                                item = item,
                                onClick = { onOpenDetail(item) },
                            )
                        }
                    }
                }
            }
        }

        // Grabaciones Cloud DVR
        if (state.recordings.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Grabaciones",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 40.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 40.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(state.recordings, key = { it.id }) { rec ->
                            Card(
                                modifier = Modifier.width(292.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF101715)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (rec.status == RecordingStatus.RECORDING) {
                                                Icon(
                                                    Icons.Outlined.FiberManualRecord,
                                                    null,
                                                    tint = Color(0xFFEF4444),
                                                    modifier = Modifier.size(12.dp),
                                                )
                                            }
                                            Text(
                                                rec.channelName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        Text(
                                            rec.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            "${rec.dateLabel} · ${rec.sizeGb} GB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.65f),
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRecording(rec.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Eliminar",
                                            tint = Color.White.copy(alpha = 0.7f),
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
}
