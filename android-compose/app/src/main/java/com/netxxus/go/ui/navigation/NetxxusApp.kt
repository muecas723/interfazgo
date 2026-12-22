package com.netxxus.go.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.model.NavTab
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.components.NetxxusMark
import com.netxxus.go.ui.components.ProfileAvatarBadge
import com.netxxus.go.ui.screens.*

/**
 * Shell adaptativo Material 3:
 * - Compact (teléfonos): Bottom NavigationBar
 * - Medium / Expanded (tablets, plegables, TV/escritorio): NavigationRail lateral
 * Incluye soporte de Predictive Back (BackHandler jerárquico).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetxxusApp(
    viewModel: NetxxusViewModel,
    widthSizeClass: WindowWidthSizeClass,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val useRail = widthSizeClass != WindowWidthSizeClass.Compact

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Predictive Back jerárquico para cerrar overlays antes de salir de la app
    BackHandler(enabled = state.playbackSession != null) {
        viewModel.closePlayer(state.playbackSession?.initialProgressSec ?: 0)
    }
    BackHandler(enabled = state.showingSearch && state.playbackSession == null) {
        viewModel.setSearchVisible(false)
    }
    BackHandler(enabled = state.showingProfiles && state.playbackSession == null) {
        viewModel.setProfilesVisible(false)
    }
    BackHandler(enabled = state.showingSettings && !state.showingProfiles && !state.showingSearch && state.playbackSession == null) {
        viewModel.setSettingsVisible(false)
    }

    var profileMenuExpanded by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxSize()) {
        if (useRail) {
            NavigationRail(
                header = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            modifier = Modifier.weight(1f),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                    ),
                    navigationIcon = {
                        if (state.showingSettings) {
                            IconButton(onClick = { viewModel.setSettingsVisible(false) }) {
                                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                            }
                        }
                    },
                    title = {
                        when {
                            state.showingSettings -> Text("Ajustes")
                            state.activeTab == NavTab.HOME && !useRail -> NetxxusMark(size = 28.dp, showWordmark = true)
                            else -> Text(state.activeTab.label)
                        }
                    },
                    actions = {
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
                    },
                )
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
                        onSelectCategory = viewModel::selectHomeCategory,
                        onPlayMedia = { item, pos -> viewModel.playMedia(item, pos) },
                        onPlayChannel = viewModel::playChannel,
                        onOpenDetail = viewModel::openMediaDetail,
                        onToggleMyList = viewModel::toggleMyList,
                        onToggleReminder = viewModel::toggleMatchReminder,
                        onGoToLiveTv = { viewModel.selectTab(NavTab.LIVE) },
                        onGoToMyContinue = {
                            viewModel.selectMyListTab(com.netxxus.go.model.MyListTab.CONTINUE)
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
                        onOpenDetail = viewModel::openMediaDetail,
                    )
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
