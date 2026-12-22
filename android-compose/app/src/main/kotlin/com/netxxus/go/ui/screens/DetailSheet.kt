package com.netxxus.go.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.core.crypto.ServidoresDecryptor
import com.netxxus.go.network.model.Episode
import com.netxxus.go.network.model.Serie
import com.netxxus.go.ui.DetailTarget
import com.netxxus.go.ui.MovieDetailUi
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.RemoteArtwork
import com.netxxus.go.ui.components.ServerRowList
import com.netxxus.go.ui.components.StateMessageBox
import com.netxxus.go.util.tmdbImageUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailSheet(
    target: DetailTarget,
    movieDetailState: UiLoadState<MovieDetailUi>,
    serieDetailState: UiLoadState<Serie>,
    selectedSeason: Int,
    episodiosState: UiLoadState<List<Episode>>,
    selectedEpisodeNumber: Int?,
    episodeServersState: UiLoadState<List<ServidoresDecryptor.Server>>,
    onDismiss: () -> Unit,
    onSelectSeason: (String, Int) -> Unit,
    onSelectEpisode: (String, Int, Int) -> Unit,
    onPlayServer: (String, ServidoresDecryptor.Server) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        when (target) {
            is DetailTarget.MovieTarget -> {
                when (movieDetailState) {
                    UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxWidth().height(220.dp), Alignment.Center) { CircularProgressIndicator() }
                    is UiLoadState.Error -> StateMessageBox("No se pudo cargar la película", movieDetailState.message, isError = true)
                    is UiLoadState.Success -> {
                        val movie = movieDetailState.data.movie
                        val servers = movieDetailState.data.servers
                        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            item {
                                Box(Modifier.fillMaxWidth().height(200.dp)) {
                                    RemoteArtwork(
                                        candidates = listOfNotNull(tmdbImageUrl(movie.imgFondo, "w780"), tmdbImageUrl(movie.imgFrente, "w500")),
                                        fallbackTitle = movie.displayTitle,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                    ) {
                                        Icon(Icons.Filled.Close, "Cerrar", tint = Color.White)
                                    }
                                }
                            }
                            item {
                                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(movie.displayTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        listOf(movie.anio, movie.duracion, movie.calidad, movie.genero).filter { it.isNotBlank() }.joinToString(" · "),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (movie.sinopsis.isNotBlank()) Text(movie.sinopsis, style = MaterialTheme.typography.bodyLarge)
                                    Text("Servidores", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    if (servers.isEmpty()) {
                                        Text("No hay servidores disponibles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        ServerRowList(servers) { srv -> onPlayServer(movie.displayTitle, srv) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is DetailTarget.SerieTarget -> {
                when (serieDetailState) {
                    UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxWidth().height(220.dp), Alignment.Center) { CircularProgressIndicator() }
                    is UiLoadState.Error -> StateMessageBox("No se pudo cargar la serie", serieDetailState.message, isError = true)
                    is UiLoadState.Success -> {
                        val serie = serieDetailState.data
                        val totalSeasons = serie.temporadas.coerceAtLeast(1)
                        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            item {
                                Box(Modifier.fillMaxWidth().height(200.dp)) {
                                    RemoteArtwork(
                                        candidates = listOfNotNull(tmdbImageUrl(serie.imgFondo, "w780"), tmdbImageUrl(serie.imgFrente, "w500")),
                                        fallbackTitle = serie.nombre,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    IconButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(12.dp)
                                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                                    ) {
                                        Icon(Icons.Filled.Close, "Cerrar", tint = Color.White)
                                    }
                                }
                            }
                            item {
                                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(serie.nombre, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    val meta = listOf(
                                        serie.anio,
                                        if (serie.temporadas > 0) "${serie.temporadas} temporadas" else "",
                                        serie.genero,
                                    ).filter { it.isNotBlank() }.joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (serie.sinopsis.isNotBlank()) Text(serie.sinopsis, style = MaterialTheme.typography.bodyLarge)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items((1..totalSeasons).toList(), key = { it }) { season ->
                                            FilterChip(
                                                selected = selectedSeason == season,
                                                onClick = { onSelectSeason(serie.slug, season) },
                                                label = { Text("Temporada $season") },
                                            )
                                        }
                                    }
                                }
                            }
                            when (episodiosState) {
                                UiLoadState.Loading -> item { Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) { CircularProgressIndicator() } }
                                is UiLoadState.Error -> item { StateMessageBox("Error al cargar episodios", episodiosState.message, isError = true) }
                                is UiLoadState.Success -> {
                                    itemsIndexed(episodiosState.data, key = { idx, ep -> "$idx-${ep.temporada}-${ep.numero}-${ep.id}" }) { _, ep ->
                                        val isSelected = selectedEpisodeNumber == ep.numero
                                        Column(
                                            modifier = Modifier
                                                .padding(horizontal = 16.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
                                                    else Color.Transparent,
                                                ),
                                        ) {
                                            ListItem(
                                                headlineContent = { Text("${ep.numero}. ${ep.titulo.ifBlank { "Episodio ${ep.numero}" }}", fontWeight = FontWeight.SemiBold) },
                                                supportingContent = { Text(ep.sinopsis.ifBlank { ep.airDate }) },
                                                trailingContent = { Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                                modifier = Modifier.clickable { onSelectEpisode(serie.slug, selectedSeason, ep.numero) },
                                            )
                                            if (isSelected) {
                                                Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                                                    when (episodeServersState) {
                                                        UiLoadState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                                                        is UiLoadState.Error -> Text(episodeServersState.message, color = MaterialTheme.colorScheme.error)
                                                        is UiLoadState.Success -> {
                                                            if (episodeServersState.data.isEmpty()) {
                                                                Text("Sin servidores disponibles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                            } else {
                                                                ServerRowList(episodeServersState.data) { srv ->
                                                                    onPlayServer("${serie.nombre} · T${selectedSeason}E${ep.numero}", srv)
                                                                }
                                                            }
                                                        }
                                                        UiLoadState.Idle -> Unit
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                UiLoadState.Idle -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}
