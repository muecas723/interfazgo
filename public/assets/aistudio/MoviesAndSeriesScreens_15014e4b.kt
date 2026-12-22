package com.netxxus.go.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.netxxus.go.core.crypto.ServidoresDecryptor
import com.netxxus.go.network.model.Episode
import com.netxxus.go.network.model.Movie
import com.netxxus.go.network.model.Serie
import com.netxxus.go.ui.MovieDetailUi
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.*
import com.netxxus.go.util.tmdbImageUrl
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun MoviesScreen(
    moviesState: UiLoadState<List<Movie>>,
    isLoadingMore: Boolean,
    detailState: UiLoadState<MovieDetailUi>,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectMovie: (Movie) -> Unit,
    onPlayServer: (String, ServidoresDecryptor.Server) -> Unit,
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()

    BackHandler(enabled = navigator.canNavigateBack()) {
        scope.launch { navigator.navigateBack() }
    }

    when (moviesState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar películas", moviesState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            val movies = moviesState.data
            if (movies.isEmpty()) {
                StateMessageBox("Sin películas disponibles", "Intentá actualizar el catálogo.", onRetry = onRetry)
                return
            }

            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                listPane = {
                    AnimatedPane {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(movies, key = { it.slug.ifBlank { it.id.toString() } }) { movie ->
                                PosterCard(
                                    title = movie.displayTitle,
                                    subtitle = listOf(movie.anio, movie.calidad).filter { it.isNotBlank() }.joinToString(" · "),
                                    imageUrl = tmdbImageUrl(movie.imgFrente, "w342"),
                                    onClick = {
                                        onSelectMovie(movie)
                                        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, movie.slug) }
                                    },
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(Modifier.size(24.dp))
                                    } else {
                                        OutlinedButton(onClick = onLoadMore) { Text("Cargar más") }
                                    }
                                }
                            }
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        when (detailState) {
                            UiLoadState.Idle -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Seleccioná una película para ver sus servidores.") }
                            UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                            is UiLoadState.Error -> StateMessageBox("No se pudo cargar el detalle", detailState.message, isError = true)
                            is UiLoadState.Success -> {
                                val movie = detailState.data.movie
                                val servers = detailState.data.servers
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 32.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    item {
                                        Box(Modifier.fillMaxWidth().height(220.dp)) {
                                            RemoteArtwork(
                                                candidates = listOfNotNull(
                                                    tmdbImageUrl(movie.imgFondo, "w780"),
                                                    tmdbImageUrl(movie.imgFrente, "w500"),
                                                ),
                                                fallbackTitle = movie.displayTitle,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            if (navigator.canNavigateBack()) {
                                                IconButton(
                                                    onClick = { scope.launch { navigator.navigateBack() } },
                                                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                                                }
                                            }
                                        }
                                    }
                                    item {
                                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(movie.displayTitle, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                listOf(movie.anio, movie.duracion, movie.calidad, movie.genero)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" · "),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (movie.sinopsis.isNotBlank()) Text(movie.sinopsis, style = MaterialTheme.typography.bodyLarge)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Servidores disponibles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (servers.isEmpty()) {
                                                Text("No se encontraron servidores para esta película.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            } else {
                                                ServerRowList(servers) { srv -> onPlayServer(movie.displayTitle, srv) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SeriesScreen(
    seriesState: UiLoadState<List<Serie>>,
    isLoadingMore: Boolean,
    detailState: UiLoadState<Serie>,
    selectedSeason: Int,
    episodiosState: UiLoadState<List<Episode>>,
    selectedEpisodeNumber: Int?,
    episodeServersState: UiLoadState<List<ServidoresDecryptor.Server>>,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onSelectSerie: (Serie) -> Unit,
    onSelectSeason: (String, Int) -> Unit,
    onSelectEpisode: (String, Int, Int) -> Unit,
    onPlayServer: (String, ServidoresDecryptor.Server) -> Unit,
) {
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()

    BackHandler(enabled = navigator.canNavigateBack()) {
        scope.launch { navigator.navigateBack() }
    }

    when (seriesState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar series", seriesState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            val series = seriesState.data
            if (series.isEmpty()) {
                StateMessageBox("Sin series disponibles", "Intentá actualizar el catálogo.", onRetry = onRetry)
                return
            }

            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                value = navigator.scaffoldValue,
                listPane = {
                    AnimatedPane {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 148.dp),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(series, key = { it.slug.ifBlank { it.id.toString() } }) { serie ->
                                PosterCard(
                                    title = serie.nombre,
                                    subtitle = listOf(serie.anio, if (serie.temporadas > 0) "${serie.temporadas} temp." else "")
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    imageUrl = tmdbImageUrl(serie.imgFrente, "w342"),
                                    onClick = {
                                        onSelectSerie(serie)
                                        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, serie.slug) }
                                    },
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(Modifier.size(24.dp))
                                    } else {
                                        OutlinedButton(onClick = onLoadMore) { Text("Cargar más") }
                                    }
                                }
                            }
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        when (detailState) {
                            UiLoadState.Idle -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Seleccioná una serie para ver temporadas y episodios.") }
                            UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                            is UiLoadState.Error -> StateMessageBox("No se pudo cargar la serie", detailState.message, isError = true)
                            is UiLoadState.Success -> {
                                val serie = detailState.data
                                val totalSeasons = serie.temporadas.coerceAtLeast(1)
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 32.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    item {
                                        Box(Modifier.fillMaxWidth().height(210.dp)) {
                                            RemoteArtwork(
                                                candidates = listOfNotNull(
                                                    tmdbImageUrl(serie.imgFondo, "w780"),
                                                    tmdbImageUrl(serie.imgFrente, "w500"),
                                                ),
                                                fallbackTitle = serie.nombre,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            if (navigator.canNavigateBack()) {
                                                IconButton(
                                                    onClick = { scope.launch { navigator.navigateBack() } },
                                                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                                                ) {
                                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                                                }
                                            }
                                        }
                                    }
                                    item {
                                        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(serie.nombre, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                                            if (serie.sinopsis.isNotBlank()) Text(serie.sinopsis, style = MaterialTheme.typography.bodyLarge)
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items((1..totalSeasons).toList()) { season ->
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
                                        is UiLoadState.Error -> item { StateMessageBox("Error en episodios", episodiosState.message, isError = true) }
                                        is UiLoadState.Success -> {
                                            items(episodiosState.data, key = { "${it.temporada}-${it.numero}-${it.id}" }) { ep ->
                                                Column(Modifier.padding(horizontal = 16.dp)) {
                                                    ListItem(
                                                        headlineContent = { Text("${ep.numero}. ${ep.titulo.ifBlank { "Episodio ${ep.numero}" }}", fontWeight = FontWeight.SemiBold) },
                                                        supportingContent = { Text(ep.sinopsis.ifBlank { ep.airDate }) },
                                                        trailingContent = { Icon(Icons.Filled.PlayArrow, null, tint = MaterialTheme.colorScheme.primary) },
                                                        modifier = Modifier.clickable { onSelectEpisode(serie.slug, selectedSeason, ep.numero) },
                                                    )
                                                    if (selectedEpisodeNumber == ep.numero) {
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
                                        UiLoadState.Idle -> Unit
                                    }
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}
