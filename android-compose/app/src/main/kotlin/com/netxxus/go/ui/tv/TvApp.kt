package com.netxxus.go.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.ui.AppTab
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.screens.DetailSheet
import com.netxxus.go.ui.screens.SettingsScreen
import com.netxxus.go.util.*

@Composable
fun TvApp(viewModel: NetxxusViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = state.activeDetail != null) { viewModel.closeDetail() }
    BackHandler(enabled = state.showingSettings && state.activeDetail == null) { viewModel.setSettingsVisible(false) }
    BackHandler(enabled = state.showingSearch && !state.showingSettings && state.activeDetail == null) { viewModel.setSearchVisible(false) }
    BackHandler(enabled = !state.showingSettings && !state.showingSearch && state.activeDetail == null && state.activeTab != AppTab.HOME) {
        viewModel.selectTab(AppTab.HOME)
    }

    TvAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TvTopNavBar(
                    activeTab = state.activeTab,
                    isSearchOpen = state.showingSearch,
                    isSettingsOpen = state.showingSettings,
                    onSelectTab = viewModel::selectTab,
                    onOpenSearch = { viewModel.setSearchVisible(true) },
                    onOpenSettings = { viewModel.setSettingsVisible(true) },
                )
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = Triple(state.showingSettings, state.showingSearch, state.activeTab),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                label = "netxxus_tv_tab",
            ) { (settingsOpen, searchOpen, tab) ->
                when {
                    settingsOpen -> SettingsScreen(
                        interfaceMode = state.interfaceMode,
                        themeMode = state.themeMode,
                        paletteId = state.paletteId,
                        useSystemDynamicColor = state.useSystemDynamicColor,
                        expressiveMotion = state.expressiveMotion,
                        onSetInterfaceMode = viewModel::setInterfaceMode,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetPalette = viewModel::setPalette,
                        onSetUseSystemDynamicColor = viewModel::setUseSystemDynamicColor,
                        onSetExpressiveMotion = viewModel::setExpressiveMotion,
                        onRefreshAll = viewModel::refreshConfigAndAll,
                    )
                    searchOpen -> TvSearchScreen(
                        query = state.searchQuery,
                        searchState = state.searchState,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        onSelectItem = { item ->
                            if (isSerieSearchType(item.tipo)) viewModel.openSerieDetail(item.slug, item.titulo)
                            else viewModel.openMovieDetail(item.slug, item.titulo)
                        },
                    )
                    tab == AppTab.HOME -> TvHomeScreen(
                        state = state,
                        onRetry = viewModel::refreshConfigAndAll,
                        onPlayCanal = { canal -> openCanal(context, canal) },
                        onOpenHomeItem = { item ->
                            when {
                                item.isChannelItem() -> openCanal(context, item.toCanal())
                                item.isSerieItem() -> viewModel.openSerieDetail(item.slug, item.displayTitle())
                                else -> viewModel.openMovieDetail(item.slug, item.displayTitle())
                            }
                        },
                        onOpenEmbed = { title, url -> openVideoServer(context, title, url) },
                        onGoToTab = viewModel::selectTab,
                        onOpenSearch = { viewModel.setSearchVisible(true) },
                    )
                    tab == AppTab.LIVE -> TvLiveGuideScreen(
                        canalesState = state.canalesState,
                        onRetry = viewModel::loadCanales,
                        onPlayCanal = { canal -> openCanal(context, canal) },
                    )
                    tab == AppTab.MOVIES -> TvMoviesScreen(
                        moviesState = state.moviesState,
                        isLoadingMore = state.isLoadingMoreMovies,
                        onRetry = { viewModel.loadMovies(reset = true) },
                        onLoadMore = { viewModel.loadMovies(reset = false) },
                        onOpenMovie = { movie -> viewModel.openMovieDetail(movie.slug, movie.displayTitle) },
                    )
                    tab == AppTab.SERIES -> TvSeriesScreen(
                        seriesState = state.seriesState,
                        isLoadingMore = state.isLoadingMoreSeries,
                        onRetry = { viewModel.loadSeries(reset = true) },
                        onLoadMore = { viewModel.loadSeries(reset = false) },
                        onOpenSerie = { serie -> viewModel.openSerieDetail(serie.slug, serie.nombre) },
                    )
                    tab == AppTab.AGENDA -> TvAgendaScreen(
                        agendaState = state.agendaState,
                        onRetry = viewModel::loadAgenda,
                        onOpenEmbed = { title, url -> openVideoServer(context, title, url) },
                    )
                }
            }
        }
    }

    state.activeDetail?.let { target ->
        DetailSheet(
            target = target,
            movieDetailState = state.movieDetailState,
            serieDetailState = state.serieDetailState,
            selectedSeason = state.selectedSeason,
            episodiosState = state.serieEpisodiosState,
            selectedEpisodeNumber = state.selectedEpisodeNumber,
            episodeServersState = state.episodeServersState,
            onDismiss = viewModel::closeDetail,
            onSelectSeason = viewModel::loadSerieSeason,
            onSelectEpisode = viewModel::loadEpisodeServers,
            onPlayServer = { title, srv -> openVideoServer(context, title, srv.streamUrl()) },
        )
    }
}
