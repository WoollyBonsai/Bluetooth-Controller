package com.example.bluetoothtrackpad

import android.app.Application

class BluetoothControllerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SettingsManager.applyTheme(this)
    }
}
