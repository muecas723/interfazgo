package com.netxxus.go.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netxxus.go.model.*
import com.netxxus.go.ui.NetxxusUiState

/**
 * Pantalla principal horizontal de Android TV para Netxxus Go:
 * - Banner hero panorámico con acciones "Ver" y "Más info" + puntos de carrusel
 * - Barra horizontal "¿Qué te gustaría ver?" (Programas | Pelis y Series | Deportes | Música | Kids)
 * - Fila "Canales en vivo" (con badge NUEVO y tarjeta especial "Guía de TV")
 * - En Deportes: hero de partido destacado + fila "Canales deportivos en vivo" con badge rojo "EN VIVO"
 * - Continuar viendo y Tendencias en formato 16:9
 */
@Composable
fun TvHomeScreen(
    state: NetxxusUiState,
    onSelectCategory: (TvCategory) -> Unit,
    onPlayMedia: (MediaItem, Int) -> Unit,
    onPlayChannel: (LiveChannel) -> Unit,
    onOpenDetail: (MediaItem) -> Unit,
    onOpenGuide: () -> Unit,
) {
    val visibleCategories = if (state.activeProfile.isKids) {
        listOf(TvCategory.KIDS, TvCategory.MUSICA, TvCategory.PROGRAMAS)
    } else {
        TvCategory.entries
    }
    val activeCategory = if (state.tvCategory in visibleCategories) state.tvCategory else visibleCategories.first()

    val heroPool = remember(activeCategory, state.visibleMedia) {
        state.visibleMedia.filter { item ->
            when (activeCategory) {
                TvCategory.PELIS_SERIES -> item.isHero
                TvCategory.PROGRAMAS -> item.kind == ContentKind.SERIES || item.isTrending
                TvCategory.DEPORTES -> item.homeCategory == HomeCategory.DEPORTES
                TvCategory.MUSICA -> item.homeCategory == HomeCategory.MUSICA
                TvCategory.KIDS -> item.homeCategory == HomeCategory.KIDS
            }
        }.ifEmpty { state.visibleMedia.take(3) }
    }

    var heroIndex by remember(activeCategory) { mutableIntStateOf(0) }
    val currentHero = heroPool.getOrNull(heroIndex % heroPool.size.coerceAtLeast(1))
    val featuredMatch = state.matches.firstOrNull { it.isLive } ?: state.matches.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 0.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // 1. Banner Hero panorámico (distinto si es Deportes)
        item {
            if (activeCategory == TvCategory.DEPORTES && featuredMatch != null) {
                TvSportsHeroBanner(
                    match = featuredMatch,
                    totalSlides = state.matches.size.coerceAtLeast(1),
                    activeSlide = heroIndex % state.matches.size.coerceAtLeast(1),
                    onPlay = {
                        val ch = state.channels.firstOrNull { it.id == featuredMatch.channelId }
                        if (ch != null) onPlayChannel(ch)
                    },
                    onMoreInfo = {
                        val item = state.visibleMedia.firstOrNull { it.homeCategory == HomeCategory.DEPORTES }
                        if (item != null) onOpenDetail(item)
                    },
                    onNextSlide = { heroIndex = (heroIndex + 1) % state.matches.size.coerceAtLeast(1) },
                    onPrevSlide = {
                        val n = state.matches.size.coerceAtLeast(1)
                        heroIndex = (heroIndex - 1 + n) % n
                    },
                )
            } else if (currentHero != null) {
                TvMediaHeroBanner(
                    item = currentHero,
                    totalSlides = heroPool.size,
                    activeSlide = heroIndex % heroPool.size.coerceAtLeast(1),
                    onPlay = { onPlayMedia(currentHero, 0) },
                    onMoreInfo = { onOpenDetail(currentHero) },
                    onNextSlide = { heroIndex = (heroIndex + 1) % heroPool.size.coerceAtLeast(1) },
                    onPrevSlide = {
                        val n = heroPool.size.coerceAtLeast(1)
                        heroIndex = (heroIndex - 1 + n) % n
                    },
                )
            }
        }

        // 2. Barra horizontal "¿Qué te gustaría ver?"
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "¿Qué te gustaría ver?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.88f),
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF101715),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        visibleCategories.forEach { cat ->
                            val selected = activeCategory == cat
                            var focused by remember { mutableStateOf(false) }
                            val bg by animateColorAsState(
                                targetValue = when {
                                    focused -> Color.White
                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> Color.Transparent
                                },
                                label = "tv_cat_bg",
                            )
                            val fg by animateColorAsState(
                                targetValue = when {
                                    focused -> Color(0xFF06110D)
                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    else -> Color.White.copy(alpha = 0.82f)
                                },
                                label = "tv_cat_fg",
                            )

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(bg)
                                    .onFocusChanged { focused = it.isFocused }
                                    .focusable()
                                    .clickable { onSelectCategory(cat) }
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cat.label,
                                    color = fg,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Fila principal de canales en vivo (con "Guía de TV" o "Canales deportivos en vivo")
        item {
            if (activeCategory == TvCategory.DEPORTES) {
                val sportsChannels = state.visibleChannels.filter { it.category == ChannelCategory.DEPORTES }
                    .ifEmpty { state.visibleChannels }
                TvRowHeader(title = "Canales deportivos en vivo")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(sportsChannels, key = { it.id }) { ch ->
                        TvLiveChannelCard(
                            channel = ch,
                            showLiveBadge = true,
                            onClick = { onPlayChannel(ch) },
                        )
                    }
                }
            } else {
                TvRowHeader(title = "Canales en vivo", badgeText = "NUEVO")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        TvGuideShortcutCard(onClick = onOpenGuide)
                    }
                    items(state.visibleChannels, key = { it.id }) { ch ->
                        TvLiveChannelCard(
                            channel = ch,
                            showLiveBadge = false,
                            onClick = { onPlayChannel(ch) },
                        )
                    }
                }
            }
        }

        // 4. Continuar viendo en formato 16:9
        if (state.continueWatching.isNotEmpty() && activeCategory != TvCategory.DEPORTES) {
            item {
                TvRowHeader(title = "Continuar viendo")
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(state.continueWatching, key = { it.mediaId }) { entry ->
                        val item = state.visibleMedia.firstOrNull { it.id == entry.mediaId } ?: return@items
                        val frac = entry.progressSec.toFloat() / item.durationSec.coerceAtLeast(1)
                        TvLandscapeMediaCard(
                            item = item,
                            progressFraction = frac,
                            subtitleOverride = entry.episodeLabel ?: "Continuar",
                            onClick = { onPlayMedia(item, entry.progressSec) },
                        )
                    }
                }
            }
        }

        // 5. Tendencias / Destacados de la categoría
        item {
            val rowItems = state.visibleMedia.filter { item ->
                when (activeCategory) {
                    TvCategory.PELIS_SERIES -> item.isTrending
                    TvCategory.PROGRAMAS -> item.kind == ContentKind.SERIES
                    TvCategory.DEPORTES -> item.homeCategory == HomeCategory.DEPORTES
                    TvCategory.MUSICA -> item.homeCategory == HomeCategory.MUSICA
                    TvCategory.KIDS -> item.homeCategory == HomeCategory.KIDS
                }
            }.ifEmpty { state.visibleMedia }

            TvRowHeader(
                title = if (activeCategory == TvCategory.PELIS_SERIES) "Tendencias en Netxxus Go"
                else "Destacados de ${activeCategory.label}",
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(rowItems, key = { it.id }) { item ->
                    TvLandscapeMediaCard(
                        item = item,
                        onClick = { onOpenDetail(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TvRowHeader(
    title: String,
    badgeText: String? = null,
) {
    Row(
        modifier = Modifier.padding(horizontal = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        if (badgeText != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF6366F1))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}

@Composable
private fun TvMediaHeroBanner(
    item: MediaItem,
    totalSlides: Int,
    activeSlide: Int,
    onPlay: () -> Unit,
    onMoreInfo: () -> Unit,
    onNextSlide: () -> Unit,
    onPrevSlide: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(372.dp)
            .background(Brush.linearGradient(item.posterColors)),
    ) {
        // Gradiente lateral y vertical para contraste nítido en 10-foot TV UI
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xE8040C09), Color(0x99040C09), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFF070C0A)),
                        startY = 260f,
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.56f)
                .padding(start = 48.dp, top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "UNA PRODUCCIÓN DESTACADA DE NETXXUS GO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.35f),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.78f)),
                ) {
                    Text(
                        text = item.rating.label,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "${item.genres.joinToString(" · ")} · ${item.year} · ${item.durationLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Text(
                text = item.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF06110D),
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onMoreInfo,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Info, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Más info", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Controles discretos para cambiar de banner con D-pad + indicadores
        if (totalSlides > 1) {
            TvHeroCarouselControls(
                total = totalSlides,
                active = activeSlide,
                onPrev = onPrevSlide,
                onNext = onNextSlide,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun TvSportsHeroBanner(
    match: SportsMatch,
    totalSlides: Int,
    activeSlide: Int,
    onPlay: () -> Unit,
    onMoreInfo: () -> Unit,
    onNextSlide: () -> Unit,
    onPrevSlide: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(372.dp)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF081F19), match.homeColor.copy(alpha = 0.4f), match.awayColor.copy(alpha = 0.45f))
                )
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xEA050D0B), Color(0x99050D0B), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color(0xFF070C0A)),
                        startY = 260f,
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.55f)
                .padding(start = 48.dp, top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (match.isLive) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFE11D48))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("EN VIVO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    text = "${match.channelName} · ${match.statusLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }

            Text(
                text = "${match.homeTeam} vs.\n${match.awayTeam}",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                color = Color.White,
                lineHeight = 42.sp,
            )

            Text(
                text = "${match.tournament} · ${match.dateTimeLabel}" +
                    if (match.scoreText != null) " · Marcador: ${match.scoreText}" else "",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.82f),
            )

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onPlay,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF06110D),
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ver", fontWeight = FontWeight.Bold)
                }
                FilledTonalButton(
                    onClick = onMoreInfo,
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Icon(Icons.Outlined.Info, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Más info", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (totalSlides > 1) {
            TvHeroCarouselControls(
                total = totalSlides,
                active = activeSlide,
                onPrev = onPrevSlide,
                onNext = onNextSlide,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun TvHeroCarouselControls(
    total: Int,
    active: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(onClick = onPrev, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.ChevronLeft, contentDescription = "Anterior", tint = Color.White.copy(alpha = 0.8f))
        }
        repeat(total) { idx ->
            val selected = idx == active
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (selected) 20.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White else Color.White.copy(alpha = 0.35f))
            )
        }
        IconButton(onClick = onNext, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.ChevronRight, contentDescription = "Siguiente", tint = Color.White.copy(alpha = 0.8f))
        }
    }
}
