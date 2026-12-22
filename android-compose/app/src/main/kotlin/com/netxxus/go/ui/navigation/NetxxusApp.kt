package com.netxxus.go.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.ui.AppTab
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.screens.*
import com.netxxus.go.util.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetxxusApp(
    viewModel: NetxxusViewModel,
    widthSizeClass: WindowWidthSizeClass,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val useLargeTopBar = state.showingSettings || state.activeTab != AppTab.HOME
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    // Predictive Back en orden jerárquico: Drawer -> Búsqueda -> Ajustes -> Volver a Inicio.
    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }
    BackHandler(enabled = state.showingSearch && !drawerState.isOpen) { viewModel.setSearchVisible(false) }
    BackHandler(enabled = state.showingSettings && !state.showingSearch && !drawerState.isOpen) { viewModel.setSettingsVisible(false) }
    BackHandler(
        enabled = !drawerState.isOpen && !state.showingSearch && !state.showingSettings &&
            state.activeDetail == null && state.activeTab != AppTab.HOME,
    ) {
        viewModel.selectTab(AppTab.HOME)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                Box(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
                    NetxxusMark(size = 34.dp, showWordmark = true)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))
                AppTab.entries.forEach { tab ->
                    val selected = !state.showingSettings && state.activeTab == tab
                    NavigationDrawerItem(
                        label = { Text(tab.label) },
                        selected = selected,
                        icon = { Icon(tabIcon(tab, selected), tab.label) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.selectTab(tab)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                NavigationDrawerItem(
                    label = { Text("Ajustes y modo TV") },
                    selected = state.showingSettings,
                    icon = { Icon(Icons.Outlined.Settings, null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.setSettingsVisible(true)
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                Spacer(Modifier.height(16.dp))
            }
        },
    ) {
        Row(Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    header = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, "Menú")
                            }
                            NetxxusMark(size = 30.dp)
                            FloatingActionButton(
                                onClick = { viewModel.setSearchVisible(true) },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                elevation = FloatingActionButtonDefaults.elevation(0.dp),
                            ) {
                                Icon(Icons.Outlined.Search, "Buscar")
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Spacer(Modifier.height(12.dp))
                    AppTab.entries.forEach { tab ->
                        val selected = !state.showingSettings && state.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(tabIcon(tab, selected), tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NavigationRailItem(
                        selected = state.showingSettings,
                        onClick = { viewModel.setSettingsVisible(true) },
                        icon = { Icon(Icons.Outlined.Settings, "Ajustes") },
                        label = { Text("Ajustes") },
                    )
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .then(if (useLargeTopBar) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    val actions: @Composable RowScope.() -> Unit = {
                        IconButton(onClick = { viewModel.setSearchVisible(true) }) {
                            Icon(Icons.Outlined.Search, "Buscar")
                        }
                        IconButton(onClick = { viewModel.setSettingsVisible(true) }) {
                            Icon(Icons.Outlined.Settings, "Ajustes")
                        }
                    }
                    if (useLargeTopBar) {
                        LargeTopAppBar(
                            title = {
                                Text(
                                    text = if (state.showingSettings) "Ajustes" else state.activeTab.label,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            navigationIcon = {
                                if (state.showingSettings) {
                                    IconButton(onClick = { viewModel.setSettingsVisible(false) }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                                    }
                                } else if (!useRail) {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Filled.Menu, "Menú")
                                    }
                                }
                            },
                            actions = actions,
                            scrollBehavior = scrollBehavior,
                            colors = TopAppBarDefaults.largeTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        )
                    } else {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            ),
                            navigationIcon = {
                                if (!useRail) {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Filled.Menu, "Menú")
                                    }
                                }
                            },
                            title = { NetxxusMark(size = 28.dp, showWordmark = true) },
                            actions = actions,
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            AppTab.entries.forEach { tab ->
                                val selected = !state.showingSettings && state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(tabIcon(tab, selected), tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                AnimatedContent(
                    targetState = Pair(state.showingSettings, state.activeTab),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    label = "netxxus_mobile_tab",
                ) { (settingsOpen, tab) ->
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
                        tab == AppTab.HOME -> HomeScreen(
                            state = state,
                            isTablet = useRail,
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
                        )
                        tab == AppTab.LIVE -> LiveTvScreen(
                            canalesState = state.canalesState,
                            onRetry = viewModel::loadCanales,
                            onPlayCanal = { canal -> openCanal(context, canal) },
                        )
                        tab == AppTab.MOVIES -> MoviesScreen(
                            moviesState = state.moviesState,
                            isLoadingMore = state.isLoadingMoreMovies,
                            activeSlug = state.activeDetail?.let { if (it is com.netxxus.go.ui.DetailTarget.MovieTarget) it.slug else null },
                            detailState = state.movieDetailState,
                            onRetry = { viewModel.loadMovies(reset = true) },
                            onLoadMore = { viewModel.loadMovies(reset = false) },
                            onSelectMovie = { movie -> viewModel.openMovieDetail(movie.slug, movie.displayTitle) },
                            onPlayServer = { title, srv -> openVideoServer(context, title, srv.streamUrl()) },
                        )
                        tab == AppTab.SERIES -> SeriesScreen(
                            seriesState = state.seriesState,
                            isLoadingMore = state.isLoadingMoreSeries,
                            activeSlug = state.activeDetail?.let { if (it is com.netxxus.go.ui.DetailTarget.SerieTarget) it.slug else null },
                            detailState = state.serieDetailState,
                            selectedSeason = state.selectedSeason,
                            episodiosState = state.serieEpisodiosState,
                            selectedEpisodeNumber = state.selectedEpisodeNumber,
                            episodeServersState = state.episodeServersState,
                            onRetry = { viewModel.loadSeries(reset = true) },
                            onLoadMore = { viewModel.loadSeries(reset = false) },
                            onSelectSerie = { serie -> viewModel.openSerieDetail(serie.slug, serie.nombre) },
                            onSelectSeason = viewModel::loadSerieSeason,
                            onSelectEpisode = viewModel::loadEpisodeServers,
                            onPlayServer = { title, srv -> openVideoServer(context, title, srv.streamUrl()) },
                        )
                        tab == AppTab.AGENDA -> AgendaScreen(
                            agendaState = state.agendaState,
                            onRetry = viewModel::loadAgenda,
                            onOpenEmbed = { title, url -> openVideoServer(context, title, url) },
                        )
                    }
                }
            }
        }
    }

    if (state.showingSearch) {
        SearchScreen(
            query = state.searchQuery,
            searchState = state.searchState,
            onQueryChange = viewModel::onSearchQueryChanged,
            onClose = { viewModel.setSearchVisible(false) },
            onSelectItem = { item ->
                viewModel.setSearchVisible(false)
                if (isSerieSearchType(item.tipo)) {
                    viewModel.openSerieDetail(item.slug, item.titulo)
                } else {
                    viewModel.openMovieDetail(item.slug, item.titulo)
                }
            },
        )
    }

    state.activeDetail?.let { target ->
        if (state.activeTab != AppTab.MOVIES && state.activeTab != AppTab.SERIES) {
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
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppTab.LIVE -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
    AppTab.MOVIES -> if (selected) Icons.Filled.Movie else Icons.Outlined.Movie
    AppTab.SERIES -> if (selected) Icons.Filled.Tv else Icons.Outlined.Tv
    AppTab.AGENDA -> if (selected) Icons.Filled.SportsSoccer else Icons.Outlined.SportsSoccer
}
