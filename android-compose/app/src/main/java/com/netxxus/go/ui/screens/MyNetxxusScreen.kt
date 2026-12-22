package com.netxxus.go.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.*
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.components.MediaPosterCard
import com.netxxus.go.ui.components.SectionHeader

@Composable
fun MyNetxxusScreen(
    state: NetxxusUiState,
    isTablet: Boolean = false,
    onSelectTab: (MyListTab) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
    onPlayMedia: (MediaItem, Int) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onRemoveContinue: (String) -> Unit,
    onDeleteRecording: (String) -> Unit,
    onToggleFavoriteChannel: (String) -> Unit,
    onExploreCatalog: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(
            selectedTabIndex = MyListTab.entries.indexOf(state.myListTab),
            containerColor = Color.Transparent,
        ) {
            MyListTab.entries.forEach { tab ->
                Tab(
                    selected = state.myListTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                )
            }
        }

        when (state.myListTab) {
            MyListTab.LIST -> {
                val favChannels = state.channels.filter { it.id in state.favoriteChannelIds }
                val savedMedia = state.visibleMedia.filter { it.id in state.myListIds }

                LazyColumn(
                    contentPadding = PaddingValues(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    item {
                        SectionHeader("Favoritos")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(favChannels, key = { it.id }) { ch ->
                                Card(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .height(96.dp)
                                        .clickable { onPlayChannel(ch) },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                ) {
                                    Box(Modifier.fillMaxSize()) {
                                        IconButton(
                                            onClick = { onToggleFavoriteChannel(ch.id) },
                                            modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
                                        ) {
                                            Icon(Icons.Filled.Star, "Quitar favorito", tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                        }
                                        Column(
                                            modifier = Modifier.align(Alignment.Center),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(ch.shortMark, color = ch.accentColor, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                            Text(ch.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader("Guardados para ver después") }

                    if (savedMedia.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text("Tu lista está vacía", style = MaterialTheme.typography.titleMedium)
                                Button(onClick = onExploreCatalog) { Text("Explorar catálogo") }
                            }
                        }
                    } else {
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(savedMedia, key = { it.id }) { item ->
                                    MediaPosterCard(item, onClick = { onOpenDetail(item) }, modifier = Modifier.width(160.dp))
                                }
                            }
                        }
                    }
                }
            }

            MyListTab.CONTINUE -> {
                LazyVerticalGrid(
                    columns = if (isTablet) GridCells.Adaptive(minSize = 168.dp) else GridCells.Fixed(3),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.continueWatching, key = { it.mediaId }) { entry ->
                        val item = state.visibleMedia.firstOrNull { it.id == entry.mediaId } ?: return@items
                        var menuOpen by remember { mutableStateOf(false) }
                        val frac = entry.progressSec.toFloat() / item.durationSec.coerceAtLeast(1)

                        Box {
                            MediaPosterCard(
                                item = item,
                                onClick = { onPlayMedia(item, entry.progressSec) },
                                progressFraction = frac,
                                subtitleOverride = entry.episodeLabel ?: "Reanudar",
                            )
                            IconButton(
                                onClick = { menuOpen = true },
                                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Opciones", tint = Color.White)
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Reanudar") },
                                    onClick = {
                                        menuOpen = false
                                        onPlayMedia(item, entry.progressSec)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Ver detalles") },
                                    onClick = {
                                        menuOpen = false
                                        onOpenDetail(item)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Quitar de la fila") },
                                    onClick = {
                                        menuOpen = false
                                        onRemoveContinue(entry.mediaId)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            MyListTab.RECORDINGS -> {
                val usedGb = state.recordings.sumOf { it.sizeGb }
                val quotaGb = 50.0
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Card(
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Espacio Cloud DVR", style = MaterialTheme.typography.titleMedium)
                                    Text("${"%.1f".format(usedGb)} / 50 GB", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                LinearProgressIndicator(
                                    progress = { (usedGb / quotaGb).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                )
                            }
                        }
                    }

                    items(state.recordings, key = { it.id }) { rec ->
                        Card(
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        when (rec.status) {
                                            RecordingStatus.RECORDING -> "Grabando ahora · ${rec.category}"
                                            RecordingStatus.COMPLETED -> "Disponible · ${rec.category}"
                                            RecordingStatus.SCHEDULED -> "Programada · ${rec.category}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (rec.status == RecordingStatus.RECORDING) Color(0xFFFF6B6B)
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                    Text(rec.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${rec.channelName} · ${rec.dateLabel} · ${rec.durationLabel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onDeleteRecording(rec.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar grabación")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
