package com.netxxus.go.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netxxus.go.network.model.Canal
import com.netxxus.go.network.model.HomeItem
import com.netxxus.go.ui.AppTab
import com.netxxus.go.ui.NetxxusUiState
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.*
import com.netxxus.go.util.*
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: NetxxusUiState,
    isTablet: Boolean,
    onRetry: () -> Unit,
    onPlayCanal: (Canal) -> Unit,
    onOpenHomeItem: (HomeItem) -> Unit,
    onOpenEmbed: (String, String) -> Unit,
    onGoToTab: (AppTab) -> Unit,
) {
    when (val home = state.homeState) {
        UiLoadState.Idle, UiLoadState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        is UiLoadState.Error -> {
            StateMessageBox("No se pudo cargar Inicio", home.message, isError = true, onRetry = onRetry)
        }
        is UiLoadState.Success -> {
            val sections = home.data
            val canales = (state.canalesState as? UiLoadState.Success)?.data
            val agenda = (state.agendaState as? UiLoadState.Success)?.data
            val safeCanales = remember(canales) { canales.orEmpty().take(12) }
            val liveAgenda = remember(agenda) { agenda.orEmpty().filter { it.isLive } }
            val heroItems = remember(sections) {
                sections.firstOrNull { it.data.isNotEmpty() }?.data?.take(5).orEmpty()
            }

            if (sections.isEmpty() && safeCanales.isEmpty() && liveAgenda.isEmpty()) {
                StateMessageBox("Sin contenido disponible", "No hay secciones para mostrar en Inicio.", onRetry = onRetry)
                return
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Accesos rápidos estilo cabecera móvil/tablet (solo tabs reales).
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        val quickTabs = listOf(AppTab.LIVE, AppTab.MOVIES, AppTab.SERIES, AppTab.AGENDA)
                        items(quickTabs, key = { it.name }) { quick ->
                            Text(
                                text = quick.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onGoToTab(quick) }
                                    .padding(vertical = 6.dp, horizontal = 2.dp),
                            )
                        }
                    }
                }

                // Hero Carousel centrado con auto-avance pausado al arrastrar.
                if (heroItems.isNotEmpty()) {
                    item {
                        val pagerState = rememberPagerState(pageCount = { heroItems.size })
                        val isDragged by pagerState.interactionSource.collectIsDraggedAsState()

                        LaunchedEffect(heroItems.size, isDragged) {
                            if (heroItems.size > 1 && !isDragged) {
                                while (true) {
                                    delay(5500L)
                                    val next = (pagerState.currentPage + 1) % heroItems.size
                                    pagerState.animateScrollToPage(next)
                                }
                            }
                        }

                        HorizontalPager(
                            state = pagerState,
                            contentPadding = PaddingValues(horizontal = if (isTablet) 24.dp else 16.dp),
                            pageSpacing = 12.dp,
                        ) { page ->
                            val item = heroItems[page]
                            val candidates = buildList {
                                tmdbImageUrl(item.imgFrente, "w780")?.let(::add)
                                addAll(channelLogoCandidates(item.logo.ifBlank { item.imgLogo }, item.slug))
                            }
                            val title = item.displayTitle()
                            val meta = listOf(
                                item.genero,
                                item.anio,
                                item.votos.takeIf { it.isNotBlank() }?.let { "★ $it" },
                            ).filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isTablet) 400.dp else 336.dp)
                                    .clickable { onOpenHomeItem(item) },
                                shape = MaterialTheme.shapes.extraLarge,
                            ) {
                                Box(Modifier.fillMaxSize()) {
                                    RemoteArtwork(candidates, title, Modifier.fillMaxSize())
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)), startY = 140f)),
                                    )
                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 22.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        if (meta.isNotBlank()) {
                                            Text(
                                                meta,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White.copy(alpha = 0.84f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = title,
                                            style = if (isTablet) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displaySmall,
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        OutlinedButton(
                                            onClick = { onOpenHomeItem(item) },
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.72f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = Color.Black.copy(alpha = 0.36f),
                                                contentColor = Color.White,
                                            ),
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, null, Modifier.size(20.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reproducir", fontWeight = FontWeight.Bold)
                                        }
                                        if (heroItems.size > 1) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                repeat(heroItems.size) { idx ->
                                                    val active = pagerState.currentPage == idx
                                                    Box(
                                                        Modifier
                                                            .size(if (active) 7.dp else 5.dp)
                                                            .clip(CircleShape)
                                                            .background(if (active) Color.White else Color.White.copy(alpha = 0.42f)),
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

                // Canales reales en vivo
                if (safeCanales.isNotEmpty()) {
                    item(contentType = "home_live_channels") {
                        SectionChevronHeader("TV en vivo") { onGoToTab(AppTab.LIVE) }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(
                                safeCanales,
                                key = { idx, c -> "$idx-${c.slug.ifBlank { c.nombre }}" },
                                contentType = { _, _ -> "channel_card" },
                            ) { _, canal ->
                                ChannelCard(
                                    canal = canal,
                                    onClick = { onPlayCanal(canal) },
                                    modifier = Modifier.width(if (isTablet) 260.dp else 210.dp),
                                )
                            }
                        }
                    }
                }

                // Agenda en vivo real
                if (liveAgenda.isNotEmpty()) {
                    item(contentType = "home_live_agenda") {
                        SectionChevronHeader("Agenda en vivo") { onGoToTab(AppTab.AGENDA) }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(
                                liveAgenda,
                                key = { idx, e -> "$idx-${e.date}-${e.hour}-${e.description}" },
                                contentType = { _, _ -> "agenda_card" },
                            ) { _, event ->
                                AgendaCard(
                                    item = event,
                                    onOpenEmbed = onOpenEmbed,
                                    modifier = Modifier.width(300.dp),
                                )
                            }
                        }
                    }
                }

                // Secciones reales de HomeResponse (keys seguras con índice y contentType para reutilizar composiciones).
                itemsIndexed(
                    sections,
                    key = { idx, s -> "$idx-${s.categoria}" },
                    contentType = { _, _ -> "home_section" },
                ) { sIdx, section ->
                    if (section.data.isNotEmpty()) {
                        SectionChevronHeader(section.categoria.ifBlank { "Destacados" }, null)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            itemsIndexed(
                                section.data,
                                key = { idx, item -> "$sIdx-$idx-${item.slug.ifBlank { item.displayTitle() }}" },
                                contentType = { _, item -> if (item.isChannelItem()) "channel_card" else "poster_card" },
                            ) { _, item ->
                                if (item.isChannelItem()) {
                                    ChannelCard(
                                        canal = item.toCanal(),
                                        onClick = { onOpenHomeItem(item) },
                                        modifier = Modifier.width(if (isTablet) 250.dp else 200.dp),
                                    )
                                } else {
                                    PosterCard(
                                        title = item.displayTitle(),
                                        subtitle = listOf(item.anio, item.genero).filter { it.isNotBlank() }.joinToString(" · "),
                                        imageUrl = tmdbImageUrl(item.imgFrente, "w342"),
                                        onClick = { onOpenHomeItem(item) },
                                        modifier = Modifier.width(if (isTablet) 168.dp else 142.dp),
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

@Composable
private fun SectionChevronHeader(title: String, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (onClick != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
