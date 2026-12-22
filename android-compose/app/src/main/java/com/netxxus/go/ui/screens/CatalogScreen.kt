package com.netxxus.go.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.ContentKind
import com.netxxus.go.model.MediaItem
import com.netxxus.go.ui.components.MediaPosterCard
import kotlinx.coroutines.launch

/**
 * Catálogo con Material 3 Adaptive ListDetailPaneScaffold:
 * - En tablets y plegables: grilla de títulos a la izquierda y ficha de detalle/episodios simultánea a la derecha.
 * - En celulares compactos: navegación lista ↔ detalle con Predictive Back.
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun CatalogScreen(
    mediaItems: List<MediaItem>,
    myListIds: Set<String>,
    onPlayMedia: (MediaItem, String?) -> Unit,
    onToggleSave: (String) -> Unit,
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    var selectedKind by remember { mutableStateOf<ContentKind?>(null) }

    val filtered = remember(mediaItems, selectedKind) {
        if (selectedKind == null) mediaItems
        else mediaItems.filter { it.kind == selectedKind }
    }
    val activeItem = remember(navigator.currentDestination?.contentKey, mediaItems) {
        mediaItems.firstOrNull { it.id == navigator.currentDestination?.contentKey }
            ?: filtered.firstOrNull()
    }

    BackHandler(enabled = navigator.canNavigateBack()) {
        scope.launch { navigator.navigateBack() }
    }

    ListDetailPaneScaffold(
        directive = navigator.scaffoldDirective,
        value = navigator.scaffoldValue,
        listPane = {
            AnimatedPane {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        text = "${filtered.size} títulos disponibles",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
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
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = {
                                    scope.launch {
                                        navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, item.id)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        detailPane = {
            AnimatedPane {
                val item = activeItem
                if (item == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Seleccioná un título para ver sus detalles.")
                    }
                } else {
                    val isSaved = item.id in myListIds
                    val seasons = remember(item) { item.episodes.map { it.season }.distinct().sorted() }
                    var selectedSeason by remember(item) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .background(Brush.linearGradient(item.posterColors)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                            )
                                        )
                                )
                                if (navigator.canNavigateBack()) {
                                    IconButton(
                                        onClick = { scope.launch { navigator.navigateBack() } },
                                        modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Volver",
                                            tint = Color.White,
                                        )
                                    }
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(20.dp),
                                )
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Filled.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${item.score} · ${item.year} · ${item.durationLabel} · ${item.rating.label} · ${item.qualityLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = { onPlayMedia(item, null) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Filled.PlayArrow, null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reproducir")
                                    }
                                    FilledTonalButton(onClick = { onToggleSave(item.id) }) {
                                        Icon(
                                            if (isSaved) Icons.Filled.Check else Icons.Filled.Bookmark,
                                            null,
                                            Modifier.size(18.dp),
                                        )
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
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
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
                                    trailingContent = {
                                        Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    modifier = Modifier.clickable { onPlayMedia(item, "T${ep.season} · E${ep.number}") },
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}
