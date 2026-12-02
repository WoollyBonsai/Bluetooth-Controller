package com.example.bluetoothtrackpad

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import java.util.concurrent.Executors

@SuppressLint("MissingPermission")
class HidManager private constructor(val context: Context) {
    companion object {
        private const val TAG = "HID"
        private const val MAX_REGISTER_RETRIES = 3

        @Volatile
        private var instance: HidManager? = null

        fun getInstance(context: Context): HidManager {
            return instance ?: synchronized(this) {
                instance ?: HidManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val callbackExecutor = Executors.newSingleThreadExecutor()

    private var hidDevice: BluetoothHidDevice? = null
    private var connectedDevice: BluetoothDevice? = null
    private var hidCallback: BluetoothHidDevice.Callback? = null
    private var sdpSettings: BluetoothHidDeviceAppSdpSettings? = null

    var isInitialized = false
        private set
    var isAppRegistered = false
        private set

    private var isProxyConnecting = false
    private var pendingReRegister = false
    private var intentionalUnregister = false
    private var retryCount = 0

    fun initialize(sdp: BluetoothHidDeviceAppSdpSettings, callback: BluetoothHidDevice.Callback) {
        hidCallback = callback
        sdpSettings = sdp

        if (connectedDevice != null && isAppRegistered) {
            callback.onAppStatusChanged(connectedDevice, true)
            callback.onConnectionStateChanged(connectedDevice, BluetoothProfile.STATE_CONNECTED)
            return
        }

        if (hidDevice != null) {
            isInitialized = true
            if (isAppRegistered) {
                callback.onAppStatusChanged(connectedDevice, true)
            } else {
                attemptRegisterApp()
            }
            return
        }

        if (isProxyConnecting) return

        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter ?: BluetoothAdapter.getDefaultAdapter() ?: return
        if (!adapter.isEnabled) {
            Log.w(TAG, "Bluetooth disabled; deferring HID proxy initialization")
            return
        }

        isProxyConnecting = true
        isInitialized = true
        val ok = adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    isProxyConnecting = false
                    hidDevice = proxy as BluetoothHidDevice
                    attemptRegisterApp()
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                if (profile == BluetoothProfile.HID_DEVICE) {
                    isProxyConnecting = false
                    hidDevice = null
                    isInitialized = false
                    isAppRegistered = false
                    connectedDevice = null
                }
            }
        }, BluetoothProfile.HID_DEVICE)

        if (!ok) {
            isProxyConnecting = false
            isInitialized = false
            Log.e(TAG, "getProfileProxy(HID_DEVICE) returned false")
            hidCallback?.onAppStatusChanged(null, false)
        }
    }

    fun reinitialize(sdp: BluetoothHidDeviceAppSdpSettings, callback: BluetoothHidDevice.Callback) {
        hidCallback = callback
        sdpSettings = sdp
        retryCount = 0

        val proxy = hidDevice
        if (proxy == null) {
            isInitialized = false
            isAppRegistered = false
            initialize(sdp, callback)
            return
        }

        if (isAppRegistered && connectedDevice == null) {
            // Unregister cleanly and wait for async teardown before re-registering
            intentionalUnregister = true
            pendingReRegister = true
            try {
                proxy.unregisterApp()
            } catch (e: Exception) {
                Log.w(TAG, "unregisterApp failed, registering directly", e)
                intentionalUnregister = false
                pendingReRegister = false
                isAppRegistered = false
                attemptRegisterApp()
                return
            }
            // Fallback in case Android does not emit onAppStatusChanged(false)
            mainHandler.postDelayed({
                if (pendingReRegister) {
                    pendingReRegister = false
                    intentionalUnregister = false
                    isAppRegistered = false
                    attemptRegisterApp()
                }
            }, 350)
        } else if (!isAppRegistered) {
            attemptRegisterApp()
        } else {
            // Already registered and connected; preserve active session
            callback.onAppStatusChanged(connectedDevice, true)
        }
    }

    private fun attemptRegisterApp() {
        val proxy = hidDevice ?: return
        val sdp = sdpSettings ?: return

        val submitted = try {
            proxy.registerApp(sdp, null, null, callbackExecutor, baseHidCallback)
        } catch (e: Exception) {
            Log.e(TAG, "registerApp threw exception", e)
            false
        }

        if (!submitted) {
            Log.w(TAG, "registerApp() returned false (attempt ${retryCount + 1}/$MAX_REGISTER_RETRIES)")
            if (retryCount < MAX_REGISTER_RETRIES) {
                val delayMs = 300L * (retryCount + 1)
                retryCount++
                mainHandler.postDelayed({ attemptRegisterApp() }, delayMs)
            } else {
                isAppRegistered = false
                hidCallback?.onAppStatusChanged(null, false)
            }
        }
    }

    fun unregister() {
        mainHandler.removeCallbacksAndMessages(null)
        pendingReRegister = false
        intentionalUnregister = true
        try {
            hidDevice?.unregisterApp()
        } catch (e: Exception) {
            Log.w(TAG, "Error during unregisterApp", e)
        }
        isAppRegistered = false
    }

    fun shutdown() {
        unregister()
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
        try {
            hidDevice?.let { adapter?.closeProfileProxy(BluetoothProfile.HID_DEVICE, it) }
        } catch (e: Exception) {
            Log.w(TAG, "closeProfileProxy error", e)
        }
        hidDevice = null
        connectedDevice = null
        isInitialized = false
        isProxyConnecting = false
    }

    fun startDiscovery() {
        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 360)
        }
        context.startActivity(intent)
    }

    fun getConnectedDevice(): BluetoothDevice? = connectedDevice

    fun getHidDevice(): BluetoothHidDevice? = hidDevice

    private val baseHidCallback = object : BluetoothHidDevice.Callback() {
        override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
            if (state == BluetoothProfile.STATE_CONNECTED) {
                connectedDevice = device
            } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                connectedDevice = null
            }
            hidCallback?.onConnectionStateChanged(device, state)
        }

        override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
            isAppRegistered = registered
            if (registered) {
                retryCount = 0
                intentionalUnregister = false
                pendingReRegister = false
                hidCallback?.onAppStatusChanged(pluggedDevice, true)
                return
            }

            if (intentionalUnregister) {
                intentionalUnregister = false
                if (pendingReRegister) {
                    pendingReRegister = false
                    mainHandler.postDelayed({ attemptRegisterApp() }, 150)
                }
                return
            }

            if (retryCount < MAX_REGISTER_RETRIES) {
                val delayMs = 350L * (retryCount + 1)
                retryCount++
                Log.w(TAG, "onAppStatusChanged(registered=false), retrying registration ($retryCount/$MAX_REGISTER_RETRIES)")
                mainHandler.postDelayed({ attemptRegisterApp() }, delayMs)
            } else {
                hidCallback?.onAppStatusChanged(pluggedDevice, false)
            }
        }
    }
}
