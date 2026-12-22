package com.netxxus.go.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netxxus.go.model.*
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.components.*
import kotlinx.coroutines.launch

/**
 * Pantalla Inicio móvil / tablet replicando al detalle las capturas de referencia:
 * - Pelis y Series / Tablet: hero alto centrado con botón "▷ Reproducir" bordeado + puntos de carrusel,
 *   "Canales en vivo >" 2-up landscape, "Continuar viendo >", y FAB expresivo "Tendencias".
 * - Deportes: hero de partido, "Canales deportivos >" en tiles oscuros,
 *   "Torneo Clausura" en fila horizontal azul estadio y "Más Deportes en vivo" con badge Replicada/En vivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: NetxxusUiState,
    isTablet: Boolean = false,
    onSelectCategory: (HomeCategory) -> Unit,
    onPlayMedia: (MediaItem, Int) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onToggleMyList: (String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onGoToLiveTv: () -> Unit,
    onGoToMyContinue: () -> Unit,
) {
    val visibleTabs = if (state.activeProfile.isKids) {
        listOf(HomeCategory.KIDS, HomeCategory.MUSICA)
    } else {
        HomeCategory.entries
    }
    val activeCategory = if (state.homeCategory in visibleTabs) state.homeCategory else visibleTabs.first()
    val heroPool = state.visibleMedia.filter {
        when (activeCategory) {
            HomeCategory.PELIS_SERIES -> it.isHero
            else -> it.homeCategory == activeCategory
        }
    }.ifEmpty { state.visibleMedia.take(3) }

    val pagerState = rememberPagerState(pageCount = { heroPool.size })
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val heroHeight = if (isTablet) 416.dp else if (activeCategory == HomeCategory.DEPORTES) 256.dp else 356.dp

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Sub-tabs: Pelis y Series | Deportes | Música | Kids
            item {
                PrimaryScrollableTabRow(
                    selectedTabIndex = visibleTabs.indexOf(activeCategory).coerceAtLeast(0),
                    edgePadding = 16.dp,
                    containerColor = Color.Transparent,
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
                ) {
                    visibleTabs.forEach { cat ->
                        Tab(
                            selected = activeCategory == cat,
                            onClick = { onSelectCategory(cat) },
                            text = { Text(cat.label, fontWeight = FontWeight.SemiBold) },
                        )
                    }
                }
            }

            // Hero Carousel (HorizontalPager con swipe nativo)
            if (heroPool.isNotEmpty()) {
                item {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp),
                        pageSpacing = 12.dp,
                    ) { page ->
                        val hero = heroPool[page]
                        val saved = hero.id in state.myListIds

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heroHeight),
                            shape = MaterialTheme.shapes.extraLarge,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Brush.linearGradient(hero.posterColors))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                                                startY = if (activeCategory == HomeCategory.DEPORTES) 40f else 180f,
                                            )
                                        )
                                )

                                // Botones discretos arriba a la derecha (info + Mi lista)
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    IconButton(
                                        onClick = { onOpenDetail(hero) },
                                        colors = IconButtonDefaults.iconButtonColors(
                                            containerColor = Color.Black.copy(alpha = 0.42f),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(Icons.Outlined.Info, contentDescription = "Más info", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onToggleMyList(hero.id) },
                                        colors = IconButtonDefaults.iconButtonColors(
                                            containerColor = Color.Black.copy(alpha = 0.42f),
                                            contentColor = Color.White,
                                        ),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            if (saved) Icons.Filled.Check else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "Mi lista",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                // Contenido centrado editorial estilo captura móvil/tablet
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "${hero.subtitle.ifBlank { hero.genres.firstOrNull().orEmpty() }} · ${hero.year} · ${hero.rating.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = hero.title.uppercase(),
                                        style = if (isTablet) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displaySmall,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        letterSpacing = 0.6.sp,
                                    )

                                    // Botón "▷ Reproducir" bordeado translúcido centrado (réplica exacta de capturas)
                                    OutlinedButton(
                                        onClick = { onPlayMedia(hero, 0) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.72f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color.Black.copy(alpha = 0.36f),
                                            contentColor = Color.White,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp),
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reproducir", fontWeight = FontWeight.Bold)
                                    }

                                    // Puntos del carrusel debajo del botón
                                    if (heroPool.size > 1) {
                                        Spacer(Modifier.height(2.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            repeat(heroPool.size) { idx ->
                                                val active = pagerState.currentPage == idx
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (active) 7.dp else 5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (active) Color.White
                                                            else Color.White.copy(alpha = 0.42f)
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeCategory == HomeCategory.DEPORTES) {
                // Canales deportivos > (tiles cuadrados oscuros)
                item {
                    ChevronSectionHeader("Canales deportivos", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.visibleChannels.filter { it.category == ChannelCategory.DEPORTES }) { ch ->
                            Card(
                                modifier = Modifier
                                    .size(width = 108.dp, height = 88.dp)
                                    .clickable { onPlayChannel(ch) },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(ch.shortMark, style = MaterialTheme.typography.titleLarge, color = ch.accentColor, fontWeight = FontWeight.ExtraBold)
                                    Text(ch.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Torneo Clausura — fila horizontal azul estadio (réplica captura deportes)
                item {
                    ChevronSectionHeader("Torneo Clausura", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.matches.filter { it.isClausura }, key = { it.id }) { match ->
                            SportsCompactTileCard(
                                match = match,
                                badgeLabel = match.statusLabel,
                                onPlay = {
                                    val ch = state.channels.firstOrNull { it.id == match.channelId }
                                    if (ch != null) onPlayChannel(ch)
                                },
                                onToggleReminder = { onToggleReminder(match.id) },
                            )
                        }
                    }
                }

                // Más Deportes en vivo — fila horizontal con etiqueta Replicada/En vivo
                item {
                    ChevronSectionHeader("Más Deportes en vivo", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.matches, key = { "live-${it.id}" }) { match ->
                            SportsCompactTileCard(
                                match = match,
                                badgeLabel = if (match.isLive) "En vivo" else "Replicada",
                                onPlay = {
                                    val ch = state.channels.firstOrNull { it.id == match.channelId }
                                    if (ch != null) onPlayChannel(ch)
                                },
                                onToggleReminder = { onToggleReminder(match.id) },
                            )
                        }
                    }
                }
            } else {
                // Canales en vivo >
                item {
                    ChevronSectionHeader("Canales en vivo", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.visibleChannels.take(6), key = { it.id }) { ch ->
                            LiveChannelPreviewCard(
                                channel = ch,
                                onClick = { onPlayChannel(ch) },
                                modifier = Modifier.width(if (isTablet) 280.dp else 218.dp),
                            )
                        }
                    }
                }

                // Continuar viendo >
                if (activeCategory == HomeCategory.PELIS_SERIES && state.continueWatching.isNotEmpty()) {
                    item {
                        ChevronSectionHeader("Continuar viendo", onGoToMyContinue)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.continueWatching, key = { it.mediaId }) { entry ->
                                val item = state.visibleMedia.firstOrNull { it.id == entry.mediaId } ?: return@items
                                val frac = entry.progressSec.toFloat() / item.durationSec.coerceAtLeast(1)
                                MediaPosterCard(
                                    item = item,
                                    onClick = { onPlayMedia(item, entry.progressSec) },
                                    modifier = Modifier.width(if (isTablet) 168.dp else 142.dp),
                                    progressFraction = frac,
                                    subtitleOverride = entry.episodeLabel ?: "Continuar",
                                )
                            }
                        }
                    }
                }

                // Tendencias en Netxxus Go
                item {
                    val trending = state.visibleMedia.filter {
                        if (activeCategory == HomeCategory.PELIS_SERIES) it.isTrending
                        else it.homeCategory == activeCategory
                    }.ifEmpty { state.visibleMedia }
                    ChevronSectionHeader(
                        if (activeCategory == HomeCategory.PELIS_SERIES) "Tendencias en Netxxus Go"
                        else "Destacados de ${activeCategory.label}",
                        onAction = null,
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(trending, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onOpenDetail(item) },
                                modifier = Modifier.width(if (isTablet) 172.dp else 150.dp),
                            )
                        }
                    }
                }
            }
        }

        // Botón flotante expresivo violeta/tertiary "Tendencias" (réplica captura móvil)
        if (activeCategory == HomeCategory.PELIS_SERIES) {
            val trendingIndex = 2 + (if (heroPool.isNotEmpty()) 1 else 0) + (if (state.continueWatching.isNotEmpty()) 1 else 0)
            ExtendedFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(index = trendingIndex) } },
                icon = { Icon(Icons.Filled.Whatshot, contentDescription = null) },
                text = { Text("Tendencias", fontWeight = FontWeight.Bold) },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}

@Composable
private fun ChevronSectionHeader(
    title: String,
    onAction: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onAction != null) Modifier.clickable(onClick = onAction) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (onAction != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SportsCompactTileCard(
    match: SportsMatch,
    badgeLabel: String,
    onPlay: () -> Unit,
    onToggleReminder: () -> Unit,
) {
    Card(
        modifier = Modifier
            .width(236.dp)
            .height(142.dp)
            .clickable(onClick = onPlay),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0A1638), Color(0xFF102A63), Color(0xFF071128))
                    )
                )
                .padding(14.dp),
        ) {
            // Cabecera: canal + estado
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = match.channelName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFF6B6B),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (match.isLive) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    }
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            // Cuerpo: equipos + escudos circulares
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = match.dateTimeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Text(
                        text = "${match.homeTeam}\nvs ${match.awayTeam}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 2,
                        lineHeight = 17.sp,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(match.homeColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(match.homeShort, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(match.awayColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(match.awayShort, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
