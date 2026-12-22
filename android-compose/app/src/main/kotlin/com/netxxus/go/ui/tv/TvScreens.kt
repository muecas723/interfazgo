package com.netxxus.go.ui.tv

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Info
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
import com.netxxus.go.ui.AppTab
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.RemoteArtwork
import com.netxxus.go.ui.components.StateMessageBox
import com.netxxus.go.util.*
import kotlinx.coroutines.delay

@Composable
fun TvHomeScreen(
    state: NetxxusUiState,
    onRetry: () -> Unit,
    onPlayCanal: (Canal) -> Unit,
    onOpenHomeItem: (HomeItem) -> Unit,
    onOpenEmbed: (String, String) -> Unit,
    onGoToTab: (AppTab) -> Unit,
    onOpenSearch: () -> Unit,
) {
    var pendingAgendaPicker by remember { mutableStateOf<AgendaItem?>(null) }

    when (val home = state.homeState) {
        UiLoadState.Idle, UiLoadState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is UiLoadState.Error -> StateMessageBox("No se pudo cargar Inicio", home.message, isError = true, onRetry = onRetry)
        is UiLoadState.Success -> {
            val sections = home.data
            val canales = (state.canalesState as? UiLoadState.Success)?.data.orEmpty()
            val liveAgenda = (state.agendaState as? UiLoadState.Success)?.data?.filter { it.isLive }.orEmpty()
            val heroItems = remember(sections) {
                sections.firstOrNull { it.data.isNotEmpty() }?.data?.take(5).orEmpty()
            }
            var heroIndex by remember(heroItems) { mutableIntStateOf(0) }

            LaunchedEffect(heroItems.size) {
                if (heroItems.size > 1) {
                    while (true) {
                        delay(7000L)
                        heroIndex = (heroIndex + 1) % heroItems.size
                    }
                }
            }

            if (sections.isEmpty() && canales.isEmpty() && liveAgenda.isEmpty()) {
                StateMessageBox("Sin contenido disponible", "Verificá la conexión con PelisJuanitaRepository.", onRetry = onRetry)
                return
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                if (heroItems.isNotEmpty()) {
                    item {
                        val safeIdx = heroIndex.coerceIn(0, heroItems.lastIndex)
                        val hero = heroItems[safeIdx]
                        val candidates = buildList {
                            tmdbImageUrl(hero.imgFrente, "w780")?.let(::add)
                            addAll(channelLogoCandidates(hero.logo.ifBlank { hero.imgLogo }, hero.slug))
                        }
                        Box(Modifier.fillMaxWidth().height(348.dp)) {
                            Crossfade(targetState = candidates to hero.displayTitle(), label = "tv_hero_fade") { (urls, title) ->
                                RemoteArtwork(urls, title, Modifier.fillMaxSize())
                            }
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xF2040B09), Color(0x99040B09), Color.Transparent),
                                    ),
                                ),
                            )
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color(0xE6040B09)),
                                        startY = 220f,
                                    ),
                                ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxWidth(0.56f)
                                    .padding(start = 44.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = hero.displayTitle(),
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val meta = listOf(hero.genero, hero.anio, hero.categoria)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, style = MaterialTheme.typography.bodyLarge, color = Color.White.copy(alpha = 0.82f))
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = { onOpenHomeItem(hero) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF06110D),
                                        ),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ver", fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenHomeItem(hero) },
                                        shape = CircleShape,
                                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    ) {
                                        Icon(Icons.Outlined.Info, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Más info")
                                    }
                                }
                                if (heroItems.size > 1) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        repeat(heroItems.size) { idx ->
                                            val active = idx == safeIdx
                                            Box(
                                                modifier = Modifier
                                                    .height(6.dp)
                                                    .width(if (active) 20.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) Color.White else Color.White.copy(alpha = 0.35f))
                                                    .clickable { heroIndex = idx },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Fila "¿Qué te gustaría ver?" fiel a la referencia TV (solo tabs reales).
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "¿Qué te gustaría ver?",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = 40.dp),
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0x99121917),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier
                                .padding(horizontal = 40.dp)
                                .fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                listOf(
                                    AppTab.LIVE.label to { onGoToTab(AppTab.LIVE) },
                                    AppTab.MOVIES.label to { onGoToTab(AppTab.MOVIES) },
                                    AppTab.SERIES.label to { onGoToTab(AppTab.SERIES) },
                                    AppTab.AGENDA.label to { onGoToTab(AppTab.AGENDA) },
                                    "Buscar" to onOpenSearch,
                                ).forEach { (label, action) ->
                                    Box(
                                        modifier = Modifier
                                            .tvFocusHighlight(
                                                shape = CircleShape,
                                                focusedScale = 1.04f,
                                                unfocusedBorderColor = Color.Transparent,
                                                borderWidth = 2.dp,
                                                onClick = action,
                                            )
                                            .padding(horizontal = 24.dp, vertical = 10.dp),
                                    ) {
                                        Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                    }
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
                            itemsIndexed(canales.take(12), key = { idx, c -> "$idx-${c.slug.ifBlank { c.nombre }}" }) { _, canal ->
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
                            itemsIndexed(liveAgenda, key = { idx, e -> "$idx-${e.date}-${e.hour}-${e.description}" }) { _, event ->
                                TvAgendaTile(event) {
                                    handleTvAgendaClick(event, onOpenEmbed) { pendingAgendaPicker = it }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(sections, key = { idx, s -> "$idx-${s.categoria}" }) { sIdx, section ->
                    if (section.data.isNotEmpty()) {
                        Text(section.categoria.ifBlank { "Destacados" }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.padding(horizontal = 40.dp))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            itemsIndexed(
                                section.data,
                                key = { idx, item -> "$sIdx-$idx-${item.slug.ifBlank { item.displayTitle() }}" },
                            ) { _, item ->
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

    pendingAgendaPicker?.let { event ->
        AgendaEmbedPickerDialog(
            event = event,
            onDismiss = { pendingAgendaPicker = null },
            onSelect = { label, url ->
                pendingAgendaPicker = null
                onOpenEmbed(label, url)
            },
        )
    }
}

/**
 * Guía de canales reales en TV con filtros por categoría y país (sin EPG ficticia).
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
            val countries = remember(all) { listOf("Todos") + all.map { it.pais }.filter { it.isNotBlank() }.distinct().sorted() }
            var selectedCat by remember { mutableStateOf("Todos") }
            var selectedPais by remember { mutableStateOf("Todos") }
            val filtered = remember(all, selectedCat, selectedPais) {
                all.filter { ch ->
                    (selectedCat == "Todos" || ch.categoria == selectedCat) &&
                        (selectedPais == "Todos" || ch.pais == selectedPais)
                }
            }

            Column(Modifier.fillMaxSize()) {
                if (categories.size > 2) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories, key = { it }) { cat ->
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(cat) })
                        }
                    }
                }
                if (countries.size > 2) {
                    LazyRow(contentPadding = PaddingValues(horizontal = 40.dp, vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(countries, key = { it }) { pais ->
                            FilterChip(selected = selectedPais == pais, onClick = { selectedPais = pais }, label = { Text(pais) })
                        }
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 232.dp),
                    contentPadding = PaddingValues(horizontal = 40.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    itemsIndexed(filtered, key = { idx, c -> "$idx-${c.slug.ifBlank { c.nombre }}" }) { _, canal ->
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
                    itemsIndexed(moviesState.data, key = { idx, m -> "$idx-${m.slug.ifBlank { m.id.toString() }}" }) { _, movie ->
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
                    itemsIndexed(seriesState.data, key = { idx, s -> "$idx-${s.slug.ifBlank { s.id.toString() }}" }) { _, serie ->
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
    var pendingAgendaPicker by remember { mutableStateOf<AgendaItem?>(null) }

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
                    itemsIndexed(agendaState.data, key = { idx, e -> "$idx-${e.date}-${e.hour}-${e.description}" }) { _, event ->
                        TvAgendaTile(event) {
                            handleTvAgendaClick(event, onOpenEmbed) { pendingAgendaPicker = it }
                        }
                    }
                }
            }
        }
    }

    pendingAgendaPicker?.let { event ->
        AgendaEmbedPickerDialog(
            event = event,
            onDismiss = { pendingAgendaPicker = null },
            onSelect = { label, url ->
                pendingAgendaPicker = null
                onOpenEmbed(label, url)
            },
        )
    }
}

@Composable
fun TvSearchScreen(
    query: String,
    searchState: UiLoadState<List<SearchItem>>,
    onQueryChange: (String) -> Unit,
    onSelectItem: (SearchItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 40.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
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
        when (searchState) {
            UiLoadState.Idle -> StateMessageBox("Búsqueda", "Escribí al menos 2 caracteres para buscar en el catálogo.")
            UiLoadState.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth(0.72f))
            is UiLoadState.Error -> StateMessageBox("Error al buscar", searchState.message, isError = true)
            is UiLoadState.Success -> {
                if (searchState.data.isEmpty()) {
                    StateMessageBox("Sin resultados", "No encontramos títulos para \"$query\".")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 232.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = 32.dp),
                    ) {
                        itemsIndexed(
                            searchState.data,
                            key = { idx, it -> "$idx-${it.tipo}-${it.slug.ifBlank { it.id.toString() }}" },
                        ) { _, item ->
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

private fun handleTvAgendaClick(
    event: AgendaItem,
    onOpenEmbed: (String, String) -> Unit,
    onPickMultiple: (AgendaItem) -> Unit,
) {
    val valid = event.embeds.filter { it.embedUrl.isNotBlank() }
    when {
        valid.size == 1 -> onOpenEmbed("${event.description} · Señal 1", valid.first().embedUrl)
        valid.size > 1 -> onPickMultiple(event)
    }
}

@Composable
private fun AgendaEmbedPickerDialog(
    event: AgendaItem,
    onDismiss: () -> Unit,
    onSelect: (String, String) -> Unit,
) {
    val valid = remember(event.embeds) { event.embeds.filter { it.embedUrl.isNotBlank() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(event.description, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Elegí una señal:", color = MaterialTheme.colorScheme.onSurfaceVariant)
                valid.forEachIndexed { idx, embed ->
                    FilledTonalButton(
                        onClick = { onSelect("${event.description} · Señal ${idx + 1}", embed.embedUrl) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Señal ${idx + 1}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
    )
}

@Composable
private fun TvCanalTile(canal: Canal, onClick: () -> Unit) {
    val logos = remember(canal.logo, canal.slug) { channelLogoCandidates(canal.logo, canal.slug) }
    Box(Modifier.width(236.dp).height(132.dp).tvFocusHighlight(onClick = onClick)) {
        RemoteArtwork(logos, canal.nombre, Modifier.fillMaxSize().padding(14.dp), contentScale = ContentScale.Fit)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)), startY = 40f)))
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFE11D48).copy(alpha = 0.9f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text("EN VIVO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold)
        }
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
    val embedCount = remember(item.embeds) { item.embeds.count { it.embedUrl.isNotBlank() } }

    Box(
        Modifier
            .width(292.dp)
            .height(148.dp)
            .tvFocusHighlight(onClick = onClick)
            .background(Color(0xFF101916))
            .padding(16.dp),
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
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (item.scoreDisplay.isNotBlank()) {
                    Text(item.scoreDisplay, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                if (embedCount > 0) {
                    Text(
                        "$embedCount ${if (embedCount == 1) "señal" else "señales"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f),
                    )
                }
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
