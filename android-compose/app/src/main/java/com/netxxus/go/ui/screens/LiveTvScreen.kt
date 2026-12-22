package com.netxxus.go.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.netxxus.go.model.ChannelCategory
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.ProgramItem

@Composable
fun LiveTvScreen(
    channels: List<LiveChannel>,
    favoriteChannelIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
    onRecordProgram: (LiveChannel, ProgramItem) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(ChannelCategory.TODOS) }
    val filtered = remember(channels, selectedCategory) {
        if (selectedCategory == ChannelCategory.TODOS) channels
        else channels.filter { it.category == selectedCategory }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("Guía de canales en vivo", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Programación actual · 21:25 · ${filtered.size} señales",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChannelCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { ch ->
            val current = ch.programs.firstOrNull {
                NetxxusSeedData.NOW_MINUTES in it.startMinutes until it.endMinutes
            } ?: ch.programs.first()
            val next = ch.programs.firstOrNull { it.id != current.id }
            val progress = ((NetxxusSeedData.NOW_MINUTES - current.startMinutes).toFloat() /
                (current.endMinutes - current.startMinutes).coerceAtLeast(1)).coerceIn(0f, 1f)
            val isFav = ch.id in favoriteChannelIds

            Card(
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(ch.surfaceTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(ch.shortMark, color = ch.accentColor, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ch.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Canal ${ch.number} · ${ch.category.label}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(ch.id) }) {
                            Icon(
                                if (isFav) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                contentDescription = "Favorito",
                                tint = if (isFav) Color(0xFFFACC15) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        FilledTonalButton(onClick = { onPlayChannel(ch) }) {
                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ver")
                        }
                    }

                    // Programa actual
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Ahora", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(current.timeLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(current.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)),
                            )
                        }
                    }

                    // Siguiente programa + grabar DVR
                    if (next != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "A continuación · ${next.timeLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(next.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = { onRecordProgram(ch, next) }) {
                                Icon(Icons.Filled.FiberManualRecord, null, Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Grabar")
                            }
                        }
                    }
                }
            }
        }
    }
}
