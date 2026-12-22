package com.netxxus.go.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
                    items(AgendaFilter.entries) { entry ->
                        FilterChip(selected = filter == entry, onClick = { filter = entry }, label = { Text(entry.label) })
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { "${it.date}-${it.hour}-${it.description}" }) { event ->
                        AgendaCard(item = event, onOpenEmbed = onOpenEmbed)
                    }
                }
            }
        }
    }
}
