package com.netxxus.go

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.pm.PackageManager

enum class InterfaceMode(val title: String) {
    AUTO("Automático"), TV("Android TV"), MOBILE("Celular")
}

object DeviceModeManager {
    private const val PREFS = "netxxus_preferences"
    private const val MODE = "interface_mode"

    fun savedMode(context: Context): InterfaceMode = runCatching {
        InterfaceMode.valueOf(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(MODE, InterfaceMode.AUTO.name)!!)
    }.getOrDefault(InterfaceMode.AUTO)

    fun saveMode(context: Context, mode: InterfaceMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(MODE, mode.name).apply()
    }

    fun isTv(context: Context, mode: InterfaceMode): Boolean {
        if (mode == InterfaceMode.TV) return true
        if (mode == InterfaceMode.MOBILE) return false
        val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return uiMode?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            !context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }
}
