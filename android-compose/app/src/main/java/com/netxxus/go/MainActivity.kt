package com.netxxus.go

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netxxus.go.model.AppUiMode
import com.netxxus.go.ui.NetxxusViewModel
import com.netxxus.go.ui.navigation.NetxxusApp
import com.netxxus.go.ui.theme.NetxxusGoTheme
import com.netxxus.go.ui.tv.TvApp
import com.netxxus.go.util.resolveTvMode

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge nativo (contenido debajo de barras de estado y navegación)
        enableEdgeToEdge()

        setContent {
            val viewModel: NetxxusViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val windowSizeClass = calculateWindowSizeClass(this)
            val isTvMode = resolveTvMode(this, uiState.settings.uiMode)

            // Permite probar/forzar orientación horizontal en modo TV o vertical en celular
            LaunchedEffect(uiState.settings.uiMode) {
                requestedOrientation = when (uiState.settings.uiMode) {
                    AppUiMode.TV -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    AppUiMode.PHONE -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    AppUiMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }

            NetxxusGoTheme(
                themeMode = uiState.settings.themeMode,
                paletteId = uiState.settings.dynamicPalette,
                useSystemDynamicColor = uiState.settings.useSystemDynamicColor,
                expressiveShapes = uiState.settings.expressiveMotion,
            ) {
                if (isTvMode) {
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
