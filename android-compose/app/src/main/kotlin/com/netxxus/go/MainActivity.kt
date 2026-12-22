package com.netxxus.go

import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.netxxus.go.core.security.NativeVault
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.navigation.NetxxusApp
import com.netxxus.go.ui.theme.NetxxusGoTheme
import com.netxxus.go.ui.theme.ThemeMode
import com.netxxus.go.ui.tv.TvApp
import dagger.hilt.android.AndroidEntryPoint

/**
 * Entry única para celular (LAUNCHER) y Android TV (LEANBACK_LAUNCHER).
 * Conserva NativeVault.checkpoint() en onResume() y decide modo Celular/TV mediante DeviceModeManager.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onResume() {
        super.onResume()
        NativeVault.checkpoint()
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val viewModel: NetxxusViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val isTv = remember(state.interfaceMode) {
                DeviceModeManager.isTv(this, state.interfaceMode)
            }

            val darkTheme = when (state.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            // Sincroniza color de íconos de barras del sistema al alternar tema claro/oscuro.
            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            LaunchedEffect(state.interfaceMode) {
                requestedOrientation = when (state.interfaceMode) {
                    InterfaceMode.TV -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    InterfaceMode.MOBILE -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    InterfaceMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            NetxxusGoTheme(
                darkTheme = darkTheme,
                paletteId = state.paletteId,
                useSystemDynamicColor = state.useSystemDynamicColor,
                expressiveMotion = state.expressiveMotion,
            ) {
                if (isTv) {
                    TvApp(viewModel = viewModel)
                } else {
                    NetxxusApp(
                        viewModel = viewModel,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                    )
                }
            }
        }
    }
}
