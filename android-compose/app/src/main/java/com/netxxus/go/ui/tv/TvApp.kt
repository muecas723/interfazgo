package com.netxxus.go.ui.tv

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.model.TvNavTab
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.screens.CastSheet
import com.netxxus.go.ui.screens.DetailSheet
import com.netxxus.go.ui.screens.PlayerScreen
import com.netxxus.go.ui.screens.SettingsScreen

/**
 * Shell horizontal principal para Android TV / Google TV (10-foot UI con control remoto D-pad).
 * Comparte el mismo NetxxusViewModel, datos y overlays que el modo celular vertical.
 */
@Composable
fun TvApp(viewModel: NetxxusViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Predictive Back / botón Atrás del control remoto de TV
    BackHandler(enabled = state.playbackSession != null) {
        viewModel.closePlayer(state.playbackSession?.initialProgressSec ?: 0)
    }
    BackHandler(enabled = state.showingProfiles && state.playbackSession == null) {
        viewModel.setProfilesVisible(false)
    }
    BackHandler(enabled = state.showingTvGuide && !state.showingProfiles && state.playbackSession == null) {
        viewModel.setTvGuideVisible(false)
    }
    BackHandler(enabled = state.showingSettings && !state.showingProfiles && !state.showingTvGuide && state.playbackSession == null) {
        viewModel.setSettingsVisible(false)
    }
    BackHandler(enabled = !state.showingSettings && !state.showingTvGuide && !state.showingProfiles && state.tvNavTab != TvNavTab.HOME && state.playbackSession == null) {
        viewModel.selectTvNavTab(TvNavTab.HOME)
    }

    TvAmbientBackground {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!state.showingProfiles) {
                    TvTopBar(
                        activeTab = state.tvNavTab,
                        isGuideOpen = state.showingTvGuide,
                        isSettingsOpen = state.showingSettings,
                        activeProfile = state.activeProfile,
                        onSelectTab = viewModel::selectTvNavTab,
                        onOpenSettings = { viewModel.setSettingsVisible(true) },
                        onOpenProfiles = { viewModel.setProfilesVisible(true) },
                    )
                }
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = Triple(state.showingSettings, state.showingTvGuide, state.tvNavTab),
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "netxxus_tv_switch",
            ) { (settingsOpen, guideOpen, tab) ->
                when {
                    settingsOpen -> SettingsScreen(
                        settings = state.settings,
                        activeProfile = state.activeProfile,
                        devices = state.devices,
                        usedDvrGb = state.recordings.sumOf { it.sizeGb },
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenProfiles = { viewModel.setProfilesVisible(true) },
                    )
                    guideOpen -> TvLiveGuideScreen(
                        channels = state.visibleChannels,
                        favoriteChannelIds = state.favoriteChannelIds,
                        onPlayChannel = viewModel::playChannel,
                        onToggleFavorite = viewModel::toggleFavoriteChannel,
                        onRecordProgram = viewModel::scheduleRecording,
                    )
                    tab == TvNavTab.HOME -> TvHomeScreen(
                        state = state,
                        onSelectCategory = viewModel::selectTvCategory,
                        onPlayMedia = { item, pos -> viewModel.playMedia(item, pos) },
                        onPlayChannel = viewModel::playChannel,
                        onOpenDetail = viewModel::openMediaDetail,
                        onOpenGuide = { viewModel.setTvGuideVisible(true) },
                    )
                    tab == TvNavTab.MY_NETXXUS -> TvMyNetxxusScreen(
                        state = state,
                        onPlayChannel = viewModel::playChannel,
                        onPlayMedia = { item, pos -> viewModel.playMedia(item, pos) },
                        onOpenDetail = viewModel::openMediaDetail,
                        onDeleteRecording = viewModel::deleteRecording,
                    )
                    else -> TvSearchScreen(
                        mediaItems = state.visibleMedia,
                        channels = state.visibleChannels,
                        recentSearches = state.recentSearches,
                        onSaveSearch = viewModel::saveSearch,
                        onOpenDetail = viewModel::openMediaDetail,
                        onPlayChannel = viewModel::playChannel,
                    )
                }
            }
        }
    }

    // Overlays compartidos con el modo celular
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

    if (state.showingProfiles) {
        TvProfilePickerScreen(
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
