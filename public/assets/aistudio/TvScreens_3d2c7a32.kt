package com.netxxus.go.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.netxxus.go.network.model.*
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.RemoteArtwork
import com.netxxus.go.ui.components.StateMessageBox
import com.netxxus.go.util.*

@Composable
fun TvHomeScreen(
    state: NetxxusUiState,
    onRetry: () -> Unit,
    onPlayCanal: (Canal) -> Unit,
    onOpenHomeItem: (HomeItem) -> Unit,
    onOpenEmbed: (String, String) -> Unit,
) {
    when (val home = state.homeState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("No se pudo cargar Inicio", home.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            val sections = home.data
            val canales = (state.canalesState as? UiLoadState.Success)?.data.orEmpty()
            val liveAgenda = (state.agendaState as? UiLoadState.Success)?.data?.filter { it.isLive }.orEmpty()
            val hero = sections.firstOrNull()?.data?.firstOrNull()

            if (sections.isEmpty() && canales.isEmpty() && liveAgenda.isEmpty()) {
                StateMessageBox("Sin contenido disponible", "Verificá la conexión con PelisJuanitaRepository.", onRetry = onRetry)
                return
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                if (hero != null) {
                    item {
                        val candidates = buildList {
                            tmdbImageUrl(hero.imgFrente, "w780")?.let(::add)
                            addAll(channelLogoCandidates(hero.logo.ifBlank { hero.imgLogo }, hero.slug))
                        }
                        Box(Modifier.fillMaxWidth().height(340.dp)) {
                            RemoteArtwork(candidates, hero.displayTitle(), Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xEA040C09), Color(0x88040C09), Color.Transparent))))
                            Column(
                                modifier = Modifier.align(Alignment.CenterStart).fillMaxWidth(0.55f).padding(start = 44.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(hero.displayTitle(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Black, color = Color.White, maxLines = 2)
                                val meta = listOf(hero.genero, hero.anio, hero.categoria).filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) Text(meta, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
                                Button(
                                    onClick = { onOpenHomeItem(hero) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                ) {
                                    Icon(Icons.Filled.PlayArrow, null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Ver", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (canales.isNotEmpty()) {
                    item {
                        Text("TV en vivo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 40.dp))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(canales.take(12), key = { it.slug.ifBlank { it.nombre } }) { canal ->
                                TvCanalTile(canal) { onPlayCanal(canal) }
                            }
                        }
                    }
                }

                if (liveAgenda.isNotEmpty()) {
                    item {
                        Text("Agenda en vivo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 40.dp))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(liveAgenda, key = { "${it.date}-${it.hour}-${it.description}" }) { event ->
                                TvAgendaTile(event) {
                                    val firstUrl = event.embeds.firstOrNull()?.embedUrl.orEmpty()
                                    if (firstUrl.isNotBlank()) onOpenEmbed(event.description, firstUrl)
                                }
                            }
                        }
                    }
                }

                items(sections, key = { it.categoria }) { section ->
                    if (section.data.isNotEmpty()) {
                        Text(section.categoria.ifBlank { "Destacados" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 40.dp))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(section.data, key = { "${section.categoria}-${it.slug.ifBlank { it.displayTitle() }}" }) { item ->
                                if (item.isChannelItem()) {
                                    TvCanalTile(item.toCanal()) { onOpenHomeItem(item) }
                                } else {
                                    TvMediaTile(item.displayTitle(), item.anio, tmdbImageUrl(item.imgFrente, "w500")) { onOpenHomeItem(item) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Guía de canales reales en TV (sin programación EPG ficticia).
 */
@Composable
fun TvLiveGuideScreen(
    canalesState: UiLoadState<List<Canal>>,
    onRetry: () -> Unit,
    onPlayCanal: (Canal) -> Unit,
) {
    when (canalesState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar canales", canalesState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            val all = canalesState.data
            if (all.isEmpty()) {
                StateMessageBox("Sin canales disponibles", "No hay señales en vivo cargadas.", onRetry = onRetry)
                return
            }
            val categories = remember(all) { listOf("Todos") + all.map { it.categoria }.filter { it.isNotBlank() }.distinct().sorted() }
            var selectedCat by remember { mutableStateOf("Todos") }
            val filtered = remember(all, selectedCat) {
                if (selectedCat == "Todos") all else all.filter { it.categoria == selectedCat }
            }

            Column(Modifier.fillMaxSize()) {
                if (categories.size > 2) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories) { cat ->
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 232.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(filtered, key = { it.slug.ifBlank { it.nombre } }) { canal ->
                        TvCanalTile(canal) { onPlayCanal(canal) }
                    }
                }
            }
        }
    }
}

@Composable
fun TvMoviesScreen(
    moviesState: UiLoadState<List<Movie>>,
    isLoadingMore: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenMovie: (Movie) -> Unit,
) {
    when (moviesState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar películas", moviesState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            if (moviesState.data.isEmpty()) {
                StateMessageBox("Sin películas", "No hay películas para mostrar.", onRetry = onRetry)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 232.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(moviesState.data, key = { it.slug.ifBlank { it.id.toString() } }) { movie ->
                        TvMediaTile(movie.displayTitle, movie.anio, tmdbImageUrl(movie.imgFondo.ifBlank { movie.imgFrente }, "w500")) { onOpenMovie(movie) }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), Alignment.Center) {
                            if (isLoadingMore) CircularProgressIndicator(Modifier.size(24.dp))
                            else OutlinedButton(onClick = onLoadMore) { Text("Cargar más") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TvSeriesScreen(
    seriesState: UiLoadState<List<Serie>>,
    isLoadingMore: Boolean,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenSerie: (Serie) -> Unit,
) {
    when (seriesState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar series", seriesState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            if (seriesState.data.isEmpty()) {
                StateMessageBox("Sin series", "No hay series para mostrar.", onRetry = onRetry)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 232.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(seriesState.data, key = { it.slug.ifBlank { it.id.toString() } }) { serie ->
                        TvMediaTile(serie.nombre, serie.anio, tmdbImageUrl(serie.imgFondo.ifBlank { serie.imgFrente }, "w500")) { onOpenSerie(serie) }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), Alignment.Center) {
                            if (isLoadingMore) CircularProgressIndicator(Modifier.size(24.dp))
                            else OutlinedButton(onClick = onLoadMore) { Text("Cargar más") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TvAgendaScreen(
    agendaState: UiLoadState<List<AgendaItem>>,
    onRetry: () -> Unit,
    onOpenEmbed: (String, String) -> Unit,
) {
    when (agendaState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("Error al cargar agenda", agendaState.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            if (agendaState.data.isEmpty()) {
                StateMessageBox("Sin eventos en agenda", "No hay eventos programados.", onRetry = onRetry)
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 290.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    items(agendaState.data, key = { "${it.date}-${it.hour}-${it.description}" }) { event ->
                        TvAgendaTile(event) {
                            val firstUrl = event.embeds.firstOrNull()?.embedUrl.orEmpty()
                            if (firstUrl.isNotBlank()) onOpenEmbed(event.description, firstUrl)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TvSearchScreen(
    query: String,
    searchState: UiLoadState<List<SearchItem>>,
    onQueryChange: (String) -> Unit,
    onSelectItem: (SearchItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 40.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("Buscar películas o series...") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Outlined.Clear, "Limpiar") }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(0.72f),
            )
        }
        when (searchState) {
            UiLoadState.Idle -> item { StateMessageBox("Búsqueda", "Escribí al menos 2 caracteres para buscar en el catálogo.") }
            UiLoadState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth(0.72f)) }
            is UiLoadState.Error -> item { StateMessageBox("Error al buscar", searchState.message, isError = true) }
            is UiLoadState.Success -> {
                if (searchState.data.isEmpty()) {
                    item { StateMessageBox("Sin resultados", "No encontramos títulos para \"$query\".") }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(searchState.data, key = { "${it.tipo}-${it.slug.ifBlank { it.id.toString() }}" }) { item ->
                                TvMediaTile(
                                    title = item.titulo,
                                    subtitle = listOf(if (isSerieSearchType(item.tipo)) "Serie" else "Película", item.fechaEstreno)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    imageUrl = tmdbImageUrl(item.imgFondo.ifBlank { item.imgFrente }, "w500"),
                                    onClick = { onSelectItem(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvCanalTile(canal: Canal, onClick: () -> Unit) {
    val logos = remember(canal.logo, canal.slug) { channelLogoCandidates(canal.logo, canal.slug) }
    Box(Modifier.width(236.dp).height(132.dp).tvFocusHighlight(onClick = onClick)) {
        RemoteArtwork(logos, canal.nombre, Modifier.fillMaxSize().padding(14.dp), contentScale = ContentScale.Fit)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)), startY = 40f)))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(canal.nombre, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(listOf(canal.categoria, canal.pais).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 1)
        }
    }
}

@Composable
private fun TvAgendaTile(item: AgendaItem, onClick: () -> Unit) {
    val badgeColor = when {
        item.isLive -> Color(0xFFE11D48)
        item.isFinished -> Color.Gray
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeText = when {
        item.isLive -> "EN VIVO"
        item.isFinished -> "FINALIZADO"
        else -> item.status.ifBlank { "PRÓXIMO" }.uppercase()
    }
    Box(
        Modifier
            .width(292.dp)
            .height(142.dp)
            .tvFocusHighlight(onClick = onClick)
            .background(Color(0xFF101916))
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOf(item.country.name, item.hour).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                )
                Box(Modifier.clip(RoundedCornerShape(4.dp)).background(badgeColor).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(badgeText, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!item.team1Logo.isNullOrBlank()) AsyncImage(model = item.team1Logo, contentDescription = null, modifier = Modifier.size(26.dp))
                Text(item.description, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (!item.team2Logo.isNullOrBlank()) AsyncImage(model = item.team2Logo, contentDescription = null, modifier = Modifier.size(26.dp))
            }
            if (item.scoreDisplay.isNotBlank()) {
                Text(item.scoreDisplay, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun TvMediaTile(title: String, subtitle: String, imageUrl: String?, onClick: () -> Unit) {
    Box(Modifier.width(244.dp).height(138.dp).tvFocusHighlight(onClick = onClick)) {
        RemoteArtwork(listOfNotNull(imageUrl), title, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)), startY = 30f)))
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1)
        }
    }
}
