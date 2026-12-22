package com.netxxus.go.util

import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import com.netxxus.go.model.AppUiMode

/**
 * Detecta si el dispositivo actual es Android TV / Google TV (Leanback).
 */
fun isTvHardware(context: Context): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val isTelevisionMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    val hasLeanback = context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    return isTelevisionMode || hasLeanback
}

/**
 * Resuelve si la app debe renderizar el modo TV horizontal o el modo Celular/Tablet.
 */
fun resolveTvMode(context: Context, requestedMode: AppUiMode): Boolean = when (requestedMode) {
    AppUiMode.TV -> true
    AppUiMode.PHONE -> false
    AppUiMode.AUTO -> isTvHardware(context)
}
