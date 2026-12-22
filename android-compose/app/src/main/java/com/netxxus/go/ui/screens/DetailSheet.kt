package com.netxxus.go.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.MediaItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    item: MediaItem,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onPlay: (MediaItem, String?) -> Unit,
    onToggleSave: () -> Unit,
) {
    val seasons = remember(item) { item.episodes.map { it.season }.distinct().sorted() }
    var selectedSeason by remember(item) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(Brush.linearGradient(item.posterColors)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                    )
                }
            }

            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                        Text(
                            text = "${item.score} · ${item.year} · ${item.durationLabel} · ${item.rating.label} · ${item.qualityLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { onPlay(item, null) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PlayArrow, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Reproducir")
                        }
                        FilledTonalButton(onClick = onToggleSave) {
                            Icon(if (isSaved) Icons.Filled.Check else Icons.Filled.Bookmark, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSaved) "Guardado" else "Mi lista")
                        }
                    }

                    Text(item.synopsis, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Géneros: ${item.genres.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Elenco: ${item.cast.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (item.episodes.isNotEmpty()) {
                item {
                    Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Episodios", style = MaterialTheme.typography.titleLarge)
                        if (seasons.size > 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                seasons.forEach { season ->
                                    FilterChip(
                                        selected = selectedSeason == season,
                                        onClick = { selectedSeason = season },
                                        label = { Text("Temporada $season") },
                                    )
                                }
                            }
                        }
                    }
                }
                items(item.episodes.filter { it.season == selectedSeason }) { ep ->
                    ListItem(
                        headlineContent = { Text(ep.title, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text("${ep.durationMin} min · ${ep.synopsis}") },
                        leadingContent = { Text("${ep.number}", style = MaterialTheme.typography.titleMedium) },
                        trailingContent = { Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.clickable { onPlay(item, "T${ep.season} · E${ep.number}") },
                    )
                }
            }
        }
    }
}
