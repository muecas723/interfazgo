package com.netxxus.go.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.model.HomeCategory
import com.netxxus.go.model.MyListTab
import com.netxxus.go.model.NavTab
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.components.ProfileAvatarBadge
import com.netxxus.go.ui.screens.*
import kotlinx.coroutines.launch

/**
 * Shell adaptativo completo Material 3 Expressive:
 * - Compact (teléfonos): Bottom NavigationBar + ModalNavigationDrawer
 * - Medium / Expanded (tablets, plegables): NavigationRail lateral + ListDetailPaneScaffold en Catálogo
 * - TopAppBar en Inicio (con dropdown de categoría estilo Deportes ▾) y LargeTopAppBar colapsable en Ajustes/TV en vivo/Mi Netxxus/Catálogo
 * - Predictive Back jerárquico (BackHandler para drawer, reproductor, búsqueda, perfiles y ajustes)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetxxusApp(
    viewModel: NetxxusViewModel,
    widthSizeClass: WindowWidthSizeClass,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact
    val isTablet = widthSizeClass != WindowWidthSizeClass.Compact
    val useLargeTopBar = state.showingSettings || state.activeTab != NavTab.HOME
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var profileMenuExpanded by remember { mutableStateOf(false) }
    var homeCategoryMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Predictive Back jerárquico
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = state.playbackSession != null && !drawerState.isOpen) {
        viewModel.closePlayer(state.playbackSession?.initialProgressSec ?: 0)
    }
    BackHandler(enabled = state.showingSearch && state.playbackSession == null && !drawerState.isOpen) {
        viewModel.setSearchVisible(false)
    }
    BackHandler(enabled = state.showingProfiles && state.playbackSession == null && !drawerState.isOpen) {
        viewModel.setProfilesVisible(false)
    }
    BackHandler(enabled = state.showingSettings && !state.showingProfiles && !state.showingSearch && state.playbackSession == null && !drawerState.isOpen) {
        viewModel.setSettingsVisible(false)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NetxxusMark(size = 34.dp, showWordmark = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        ProfileAvatarBadge(state.activeProfile.name, state.activeProfile.avatarBg, size = 34.dp)
                        Column {
                            Text(state.activeProfile.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (state.activeProfile.isKids) "Modo Kids activo" else "Perfil principal",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))

                NavTab.entries.forEach { tab ->
                    val selected = !state.showingSettings && state.activeTab == tab
                    NavigationDrawerItem(
                        label = { Text(tab.label) },
                        selected = selected,
                        icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            viewModel.selectTab(tab)
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }

                Spacer(Modifier.weight(1f))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { Text("Cambiar perfil") },
                    selected = false,
                    icon = { Icon(Icons.Outlined.Group, contentDescription = null) },
                    onClick = {
                        scope.launch { drawerState.close() }
                        viewModel.setProfilesVisible(true)
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Ajustes y Material You") },
                    selected = state.showingSettings,
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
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
        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    header = {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Filled.Menu, contentDescription = "Menú")
                            }
                            IconButton(onClick = { viewModel.selectTab(NavTab.HOME) }) {
                                NetxxusMark(size = 32.dp)
                            }
                            FloatingActionButton(
                                onClick = { viewModel.setSearchVisible(true) },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = "Buscar")
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Spacer(Modifier.height(12.dp))
                    NavTab.entries.forEach { tab ->
                        val selected = !state.showingSettings && state.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NavigationRailItem(
                        selected = state.showingSettings,
                        onClick = { viewModel.setSettingsVisible(true) },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = "Ajustes") },
                        label = { Text("Ajustes") },
                    )
                    IconButton(
                        onClick = { viewModel.setProfilesVisible(true) },
                        modifier = Modifier.padding(bottom = 12.dp),
                    ) {
                        ProfileAvatarBadge(state.activeProfile.name, state.activeProfile.avatarBg, size = 34.dp)
                    }
                }
            }

            Scaffold(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (useLargeTopBar) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        else Modifier
                    ),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    val topActions: @Composable RowScope.() -> Unit = {
                        IconButton(onClick = { viewModel.setCastVisible(true) }) {
                            Icon(
                                Icons.Outlined.Cast,
                                contentDescription = "Transmitir",
                                tint = if (state.activeCastDeviceId != null) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(onClick = { viewModel.setSearchVisible(true) }) {
                            Icon(Icons.Outlined.Search, contentDescription = "Buscar")
                        }
                        Box {
                            IconButton(onClick = { profileMenuExpanded = true }) {
                                ProfileAvatarBadge(
                                    name = state.activeProfile.name,
                                    bgColor = state.activeProfile.avatarBg,
                                    size = 32.dp,
                                )
                            }
                            DropdownMenu(
                                expanded = profileMenuExpanded,
                                onDismissRequest = { profileMenuExpanded = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Cambiar perfil (${state.activeProfile.name})") },
                                    leadingIcon = { Icon(Icons.Outlined.Group, null) },
                                    onClick = {
                                        profileMenuExpanded = false
                                        viewModel.setProfilesVisible(true)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Ajustes y Material You") },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                    onClick = {
                                        profileMenuExpanded = false
                                        viewModel.setSettingsVisible(true)
                                    },
                                )
                            }
                        }
                    }

                    if (useLargeTopBar) {
                        LargeTopAppBar(
                            scrollBehavior = scrollBehavior,
                            colors = TopAppBarDefaults.largeTopAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            navigationIcon = {
                                if (state.showingSettings) {
                                    IconButton(onClick = { viewModel.setSettingsVisible(false) }) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                                    }
                                } else if (!useRail) {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Filled.Menu, contentDescription = "Menú")
                                    }
                                }
                            },
                            title = {
                                Text(
                                    text = if (state.showingSettings) "Ajustes" else state.activeTab.label,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            actions = topActions,
                        )
                    } else {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                            ),
                            navigationIcon = {
                                if (!useRail) {
                                    IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                        Icon(Icons.Filled.Menu, contentDescription = "Menú")
                                    }
                                }
                            },
                            title = {
                                // Réplica del selector "Deportes ▾" junto al logo (captura móvil)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    NetxxusMark(
                                        size = 28.dp,
                                        showWordmark = state.homeCategory != HomeCategory.DEPORTES && !useRail,
                                    )
                                    if (state.homeCategory == HomeCategory.DEPORTES || useRail) {
                                        Box {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { homeCategoryMenuExpanded = true }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    text = state.homeCategory.label,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                                Icon(
                                                    Icons.Filled.ArrowDropDown,
                                                    contentDescription = "Cambiar categoría",
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = homeCategoryMenuExpanded,
                                                onDismissRequest = { homeCategoryMenuExpanded = false },
                                            ) {
                                                val cats = if (state.activeProfile.isKids) {
                                                    listOf(HomeCategory.KIDS, HomeCategory.MUSICA)
                                                } else HomeCategory.entries
                                                cats.forEach { cat ->
                                                    DropdownMenuItem(
                                                        text = { Text(cat.label) },
                                                        onClick = {
                                                            homeCategoryMenuExpanded = false
                                                            viewModel.selectHomeCategory(cat)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                            actions = topActions,
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                            NavTab.entries.forEach { tab ->
                                val selected = !state.showingSettings && state.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = { Icon(tabIcon(tab, selected), contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                AnimatedContent(
                    targetState = Triple(state.showingSettings, state.activeTab, state.activeProfileId),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    label = "netxxus_screen_switch",
                ) { (settingsOpen, tab, _) ->
                    when {
                        settingsOpen -> SettingsScreen(
                            settings = state.settings,
                            activeProfile = state.activeProfile,
                            devices = state.devices,
                            usedDvrGb = state.recordings.sumOf { it.sizeGb },
                            onUpdateSettings = viewModel::updateSettings,
                            onOpenProfiles = { viewModel.setProfilesVisible(true) },
                        )
                        tab == NavTab.HOME -> HomeScreen(
                            state = state,
                            isTablet = isTablet,
                            onSelectCategory = viewModel::selectHomeCategory,
                            onPlayMedia = { item, pos -> viewModel.playMedia(item, pos) },
                            onPlayChannel = viewModel::playChannel,
                            onOpenDetail = viewModel::openMediaDetail,
                            onToggleMyList = viewModel::toggleMyList,
                            onToggleReminder = viewModel::toggleMatchReminder,
                            onGoToLiveTv = { viewModel.selectTab(NavTab.LIVE) },
                            onGoToMyContinue = {
                                viewModel.selectMyListTab(MyListTab.CONTINUE)
                                viewModel.selectTab(NavTab.MY_LIST)
                            },
                        )
                        tab == NavTab.LIVE -> LiveTvScreen(
                            channels = state.visibleChannels,
                            favoriteChannelIds = state.favoriteChannelIds,
                            onToggleFavorite = viewModel::toggleFavoriteChannel,
                            onPlayChannel = viewModel::playChannel,
                            onRecordProgram = viewModel::scheduleRecording,
                        )
                        tab == NavTab.MY_LIST -> MyNetxxusScreen(
                            state = state,
                            isTablet = isTablet,
                            onSelectTab = viewModel::selectMyListTab,
                            onPlayChannel = viewModel::playChannel,
                            onPlayMedia = { item, pos -> viewModel.playMedia(item, pos) },
                            onOpenDetail = viewModel::openMediaDetail,
                            onRemoveContinue = viewModel::removeContinueWatching,
                            onDeleteRecording = viewModel::deleteRecording,
                            onToggleFavoriteChannel = viewModel::toggleFavoriteChannel,
                            onExploreCatalog = { viewModel.selectTab(NavTab.CATALOG) },
                        )
                        else -> CatalogScreen(
                            mediaItems = state.visibleMedia,
                            myListIds = state.myListIds,
                            onPlayMedia = { item, epLabel -> viewModel.playMedia(item, 0, epLabel) },
                            onToggleSave = viewModel::toggleMyList,
                        )
                    }
                }
            }
        }
    }

    // Overlays / Sheets
    state.selectedMedia?.let { media ->
        DetailSheet(
            item = media,
            isSaved = media.id in state.myListIds,
            onDismiss = { viewModel.openMediaDetail(null) },
            onPlay = { item, epLabel -> viewModel.playMedia(item, 0, epLabel) },
            onToggleSave = { viewModel.toggleMyList(media.id) },
        )
    }

    if (state.showingCast) {
        CastSheet(
            devices = state.devices,
            activeDeviceId = state.activeCastDeviceId,
            onSelectDevice = viewModel::selectCastDevice,
            onDismiss = { viewModel.setCastVisible(false) },
        )
    }

    if (state.showingSearch) {
        SearchScreen(
            mediaItems = state.visibleMedia,
            channels = state.visibleChannels,
            matches = state.matches,
            recentSearches = state.recentSearches,
            onSaveSearch = viewModel::saveSearch,
            onClearRecent = viewModel::clearRecentSearches,
            onClose = { viewModel.setSearchVisible(false) },
            onOpenDetail = {
                viewModel.setSearchVisible(false)
                viewModel.openMediaDetail(it)
            },
            onPlayChannel = {
                viewModel.setSearchVisible(false)
                viewModel.playChannel(it)
            },
        )
    }

    if (state.showingProfiles) {
        ProfilePickerScreen(
            profiles = state.profiles,
            activeProfileId = state.activeProfileId,
            parentalPin = state.settings.parentalPin,
            onSelectProfile = viewModel::selectProfile,
            onAddProfile = viewModel::addProfile,
            onClose = { viewModel.setProfilesVisible(false) },
        )
    }

    state.playbackSession?.let { session ->
        PlayerScreen(
            session = session,
            channels = state.visibleChannels,
            defaultQuality = state.settings.wifiQuality,
            onClose = viewModel::closePlayer,
            onOpenCast = { viewModel.setCastVisible(true) },
            onSwitchChannel = viewModel::playChannel,
        )
    }
}

private fun tabIcon(tab: NavTab, selected: Boolean) = when (tab) {
    NavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    NavTab.LIVE -> if (selected) Icons.Filled.LiveTv else Icons.Outlined.LiveTv
    NavTab.MY_LIST -> if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline
    NavTab.CATALOG -> if (selected) Icons.Filled.Explore else Icons.Outlined.Explore
}
