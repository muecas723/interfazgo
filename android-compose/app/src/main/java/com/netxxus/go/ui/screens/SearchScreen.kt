package com.netxxus.go.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.LiveChannel
import com.netxxus.go.model.MediaItem
import com.netxxus.go.model.SportsMatch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    mediaItems: List<MediaItem>,
    channels: List<LiveChannel>,
    matches: List<SportsMatch>,
    recentSearches: List<String>,
    onSaveSearch: (String) -> Unit,
    onClearRecent: () -> Unit,
    onClose: () -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val normalized = query.trim().lowercase()

    val mediaResults = remember(normalized, mediaItems) {
        if (normalized.isEmpty()) emptyList()
        else mediaItems.filter {
            it.title.lowercase().contains(normalized) ||
                it.genres.any { g -> g.lowercase().contains(normalized) }
        }
    }
    val channelResults = remember(normalized, channels) {
        if (normalized.isEmpty()) emptyList()
        else channels.filter {
            it.name.lowercase().contains(normalized) || it.number.contains(normalized)
        }
    }
    val matchResults = remember(normalized, matches) {
        if (normalized.isEmpty()) emptyList()
        else matches.filter {
            it.homeTeam.lowercase().contains(normalized) || it.awayTeam.lowercase().contains(normalized)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        SearchBar(
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = { query = it },
                    onSearch = { if (query.isNotBlank()) onSaveSearch(query) },
                    expanded = true,
                    onExpandedChange = { if (!it) onClose() },
                    placeholder = { Text("Buscá películas, series, canales...") },
                    leadingIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cerrar")
                        }
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Limpiar")
                            }
                        }
                    },
                )
            },
            expanded = true,
            onExpandedChange = { if (!it) onClose() },
        ) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (normalized.isEmpty()) {
                    if (recentSearches.isNotEmpty()) {
                        item {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Búsquedas recientes", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onClearRecent) { Text("Borrar") }
                            }
                        }
                        items(recentSearches) { term ->
                            ListItem(
                                headlineContent = { Text(term) },
                                leadingContent = { Icon(Icons.Filled.History, null) },
                                modifier = Modifier.clickable { query = term },
                            )
                        }
                    }
                } else {
                    items(channelResults) { ch ->
                        ListItem(
                            headlineContent = { Text(ch.name) },
                            supportingContent = { Text("Canal ${ch.number} · En vivo") },
                            trailingContent = { Icon(Icons.Filled.PlayArrow, null) },
                            modifier = Modifier.clickable {
                                onSaveSearch(query)
                                onPlayChannel(ch)
                            },
                        )
                    }
                    items(matchResults) { match ->
                        ListItem(
                            headlineContent = { Text("${match.homeTeam} vs ${match.awayTeam}") },
                            supportingContent = { Text("${match.tournament} · ${match.statusLabel}") },
                        )
                    }
                    items(mediaResults) { item ->
                        ListItem(
                            headlineContent = { Text(item.title) },
                            supportingContent = { Text("${item.year} · ${item.genres.joinToString(", ")}") },
                            modifier = Modifier.clickable {
                                onSaveSearch(query)
                                onOpenDetail(item)
                            },
                        )
                    }
                }
            }
        }
    }
}
