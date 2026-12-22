package com.netxxus.go.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.ContentKind
import com.netxxus.go.model.MediaItem
import com.netxxus.go.ui.components.MediaPosterCard

@Composable
fun CatalogScreen(
    mediaItems: List<MediaItem>,
    onOpenDetail: (MediaItem) -> Unit,
) {
    var selectedKind by remember { mutableStateOf<ContentKind?>(null) }
    val filtered = remember(mediaItems, selectedKind) {
        if (selectedKind == null) mediaItems
        else mediaItems.filter { it.kind == selectedKind }
    }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Explorar catálogo", style = MaterialTheme.typography.headlineMedium)
            Text(
                "${filtered.size} títulos disponibles",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = selectedKind == null,
                    onClick = { selectedKind = null },
                    label = { Text("Todo") },
                )
            }
            items(
                listOf(
                    ContentKind.MOVIE to "Películas",
                    ContentKind.SERIES to "Series",
                    ContentKind.CONCERT to "Música",
                    ContentKind.KIDS to "Kids",
                )
            ) { (kind, label) ->
                FilterChip(
                    selected = selectedKind == kind,
                    onClick = { selectedKind = kind },
                    label = { Text(label) },
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(filtered, key = { it.id }) { item ->
                MediaPosterCard(item = item, onClick = { onOpenDetail(item) })
            }
        }
    }
}
