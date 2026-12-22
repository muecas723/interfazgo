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
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netxxus.go.model.*
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.components.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: NetxxusUiState,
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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 92.dp),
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

            // Hero Carousel con HorizontalPager (gesto swipe nativo)
            if (heroPool.isNotEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            pageSpacing = 12.dp,
                        ) { page ->
                            val hero = heroPool[page]
                            val saved = hero.id in state.myListIds
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(272.dp),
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
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            text = "${hero.genres.firstOrNull().orEmpty()} · ${hero.year} · ${hero.qualityLabel} · ${hero.rating.label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.85f),
                                        )
                                        Text(
                                            text = hero.title,
                                            style = MaterialTheme.typography.displaySmall,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onPlayMedia(hero, 0) }) {
                                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Reproducir")
                                            }
                                            FilledTonalButton(
                                                onClick = { onOpenDetail(hero) },
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = Color.White.copy(alpha = 0.18f),
                                                    contentColor = Color.White,
                                                ),
                                            ) {
                                                Icon(Icons.Outlined.Info, null, Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Más info")
                                            }
                                            IconButton(
                                                onClick = { onToggleMyList(hero.id) },
                                                colors = IconButtonDefaults.iconButtonColors(
                                                    containerColor = Color.White.copy(alpha = 0.18f),
                                                    contentColor = Color.White,
                                                ),
                                            ) {
                                                Icon(
                                                    if (saved) Icons.Filled.Check else Icons.Outlined.BookmarkBorder,
                                                    contentDescription = "Mi lista",
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (heroPool.size > 1) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(heroPool.size) { idx ->
                                    val active = pagerState.currentPage == idx
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(if (active) 22.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (active) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.outlineVariant
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeCategory == HomeCategory.DEPORTES) {
                item {
                    SectionHeader("Canales deportivos", "Ver guía", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.visibleChannels.filter { it.category == ChannelCategory.DEPORTES }) { ch ->
                            Card(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(96.dp)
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
                                    Text(ch.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                item { SectionHeader("Torneo Clausura", "Ver guía", onGoToLiveTv) }
                items(state.matches.filter { it.isClausura }) { match ->
                    MatchCard(
                        match = match,
                        onPlay = {
                            val ch = state.channels.firstOrNull { it.id == match.channelId }
                            if (ch != null) onPlayChannel(ch)
                        },
                        onToggleReminder = { onToggleReminder(match.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                item { SectionHeader("Más Deportes en vivo") }
                items(state.matches.filterNot { it.isClausura }) { match ->
                    MatchCard(
                        match = match,
                        onPlay = {
                            val ch = state.channels.firstOrNull { it.id == match.channelId }
                            if (ch != null) onPlayChannel(ch)
                        },
                        onToggleReminder = { onToggleReminder(match.id) },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                item {
                    SectionHeader("Canales en vivo", "Ver guía", onGoToLiveTv)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.visibleChannels.take(6)) { ch ->
                            LiveChannelPreviewCard(ch, onClick = { onPlayChannel(ch) })
                        }
                    }
                }

                if (activeCategory == HomeCategory.PELIS_SERIES && state.continueWatching.isNotEmpty()) {
                    item {
                        SectionHeader("Continuar viendo", "Ver todo", onGoToMyContinue)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.continueWatching) { entry ->
                                val item = state.visibleMedia.firstOrNull { it.id == entry.mediaId } ?: return@items
                                val frac = entry.progressSec.toFloat() / item.durationSec.coerceAtLeast(1)
                                MediaPosterCard(
                                    item = item,
                                    onClick = { onPlayMedia(item, entry.progressSec) },
                                    modifier = Modifier.width(156.dp),
                                    progressFraction = frac,
                                    subtitleOverride = entry.episodeLabel ?: "Continuar",
                                )
                            }
                        }
                    }
                }

                item {
                    val trending = state.visibleMedia.filter {
                        if (activeCategory == HomeCategory.PELIS_SERIES) it.isTrending
                        else it.homeCategory == activeCategory
                    }.ifEmpty { state.visibleMedia }
                    SectionHeader(
                        if (activeCategory == HomeCategory.PELIS_SERIES) "Tendencias en Netxxus Go"
                        else "Destacados de ${activeCategory.label}"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(trending) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onOpenDetail(item) },
                                modifier = Modifier.width(160.dp),
                            )
                        }
                    }
                }
            }
        }

        // Botón flotante expresivo "Tendencias"
        if (activeCategory == HomeCategory.PELIS_SERIES) {
            val trendingIndex = 2 + (if (heroPool.isNotEmpty()) 1 else 0) + (if (state.continueWatching.isNotEmpty()) 1 else 0)
            ExtendedFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(index = trendingIndex) } },
                icon = { Icon(Icons.Filled.Whatshot, contentDescription = null) },
                text = { Text("Tendencias") },
                containerColor = MaterialTheme.colorScheme.tertiary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }
}
