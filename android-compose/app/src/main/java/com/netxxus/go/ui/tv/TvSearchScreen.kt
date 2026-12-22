package com.netxxus.go.ui.tv

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.MediaItem

/**
 * Pantalla horizontal de búsqueda para Android TV.
 */
@Composable
fun TvSearchScreen(
    mediaItems: List<MediaItem>,
    channels: List<LiveChannel>,
    recentSearches: List<String>,
    onSaveSearch: (String) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val tokens = remember(query) {
        query.trim().lowercase().split("\\s+".toRegex()).filter { it.isNotEmpty() }
    }

    val matchedMedia = remember(tokens, mediaItems) {
        if (tokens.isEmpty()) mediaItems
        else mediaItems.filter { item ->
            val hay = "${item.title} ${item.synopsis} ${item.genres.joinToString(" ")}".lowercase()
            tokens.all { it in hay }
        }
    }

    val matchedChannels = remember(tokens, channels) {
        if (tokens.isEmpty()) channels
        else channels.filter { ch ->
            val hay = "${ch.name} ${ch.shortMark} ${ch.number} ${ch.category.label}".lowercase()
            tokens.all { it in hay }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 40.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar películas, series, canales o deportes...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(0.7f),
            )
        }

        if (recentSearches.isNotEmpty() && query.isEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(recentSearches) { term ->
                        AssistChip(
                            onClick = { query = term },
                            label = { Text(term) },
                        )
                    }
                }
            }
        }

        if (matchedChannels.isNotEmpty()) {
            item {
                Text(
                    "Canales en vivo (${matchedChannels.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(matchedChannels, key = { it.id }) { ch ->
                        TvLiveChannelCard(
                            channel = ch,
                            onClick = {
                                if (query.isNotBlank()) onSaveSearch(query)
                                onPlayChannel(ch)
                            },
                        )
                    }
                }
            }
        }

        if (matchedMedia.isNotEmpty()) {
            item {
                Text(
                    "Películas y series (${matchedMedia.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(matchedMedia, key = { it.id }) { item ->
                        TvLandscapeMediaCard(
                            item = item,
                            onClick = {
                                if (query.isNotBlank()) onSaveSearch(query)
                                onOpenDetail(item)
                            },
                        )
                    }
                }
            }
        }
    }
}
