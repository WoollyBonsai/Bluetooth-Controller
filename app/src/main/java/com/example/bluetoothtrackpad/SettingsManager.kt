package com.example.bluetoothtrackpad

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate

object SettingsManager {
    private const val PREFS_NAME = "BluetoothTrackpadPrefs"
    private const val GLOBAL_INDEX = -1
    private const val KEY_DARK_MODE = "dark_mode_enabled"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isDarkMode(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_DARK_MODE, false)
    }

    fun setDarkMode(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun applyTheme(context: Context) {
        val mode = if (isDarkMode(context)) {
            AppCompatDelegate.MODE_NIGHT_YES
        } else {
            AppCompatDelegate.MODE_NIGHT_NO
        }
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    fun isGyroEnabled(context: Context, layoutIndex: Int = GLOBAL_INDEX): Boolean {
        val prefs = getPrefs(context)
        val specificKey = "gyro_enabled_$layoutIndex"
        if (prefs.contains(specificKey)) {
            return prefs.getBoolean(specificKey, false)
        }
        return prefs.getBoolean("gyro_enabled_$GLOBAL_INDEX", false)
    }

    fun setGyroEnabled(context: Context, layoutIndex: Int = GLOBAL_INDEX, enabled: Boolean) {
        getPrefs(context).edit().putBoolean("gyro_enabled_$layoutIndex", enabled).apply()
    }

    fun getSensitivity(context: Context, layoutIndex: Int = GLOBAL_INDEX): Int {
        val prefs = getPrefs(context)
        val specificKey = "sensitivity_$layoutIndex"
        if (prefs.contains(specificKey)) {
            return prefs.getInt(specificKey, 50)
        }
        return prefs.getInt("sensitivity_$GLOBAL_INDEX", 50)
    }

    fun setSensitivity(context: Context, layoutIndex: Int = GLOBAL_INDEX, sensitivity: Int) {
        getPrefs(context).edit().putInt("sensitivity_$layoutIndex", sensitivity).apply()
    }

    fun getTrackpadButtonPosition(context: Context): String {
        return getPrefs(context).getString("trackpad_btn_pos", "Bottom") ?: "Bottom"
    }

    fun setTrackpadButtonPosition(context: Context, position: String) {
        getPrefs(context).edit().putString("trackpad_btn_pos", position).apply()
    }
}
