package com.netxxus.go.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.netxxus.go.network.model.AgendaItem
import com.netxxus.go.ui.UiLoadState
import com.netxxus.go.ui.components.AgendaCard
import com.netxxus.go.ui.components.StateMessageBox

private enum class AgendaFilter(val label: String) {
    ALL("Todos"),
    LIVE("En vivo"),
    UPCOMING("Próximos"),
    FINISHED("Finalizados"),
}

@Composable
fun AgendaScreen(
    agendaState: UiLoadState<List<AgendaItem>>,
    onRetry: () -> Unit,
    onOpenEmbed: (title: String, url: String) -> Unit,
) {
    when (agendaState) {
        UiLoadState.Idle, UiLoadState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        is UiLoadState.Error -> {
            StateMessageBox("Error al cargar agenda", agendaState.message, isError = true, onRetry = onRetry)
        }
        is UiLoadState.Success -> {
            val all = agendaState.data
            if (all.isEmpty()) {
                StateMessageBox("Sin eventos en agenda", "No hay partidos ni señales programadas en este momento.", onRetry = onRetry)
                return
            }

            val liveCount = remember(all) { all.count { it.isLive } }
            var filter by remember { mutableStateOf(AgendaFilter.ALL) }
            val filtered = remember(all, filter) {
                when (filter) {
                    AgendaFilter.ALL -> all
                    AgendaFilter.LIVE -> all.filter { it.isLive }
                    AgendaFilter.UPCOMING -> all.filter { !it.isLive && !it.isFinished }
                    AgendaFilter.FINISHED -> all.filter { it.isFinished }
                }
            }

            Column(Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(AgendaFilter.entries, key = { it.name }) { entry ->
                        val labelText = if (entry == AgendaFilter.LIVE && liveCount > 0) {
                            "${entry.label} ($liveCount)"
                        } else entry.label
                        FilterChip(
                            selected = filter == entry,
                            onClick = { filter = entry },
                            leadingIcon = if (entry == AgendaFilter.LIVE && liveCount > 0) {
                                {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFE11D48)),
                                    )
                                }
                            } else null,
                            label = { Text(labelText) },
                        )
                    }
                }
                Text(
                    text = "${filtered.size} ${if (filtered.size == 1) "evento" else "eventos"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                )
                if (filtered.isEmpty()) {
                    StateMessageBox("Sin eventos en este filtro", "Probá eligiendo otra categoría.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(filtered, key = { idx, e -> "$idx-${e.date}-${e.hour}-${e.description}" }) { _, event ->
                            AgendaCard(item = event, onOpenEmbed = onOpenEmbed)
                        }
                    }
                }
            }
        }
    }
}
