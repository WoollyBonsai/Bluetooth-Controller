package com.example.bluetoothtrackpad

import android.content.Intent
import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHidDevice
import android.bluetooth.BluetoothHidDeviceAppSdpSettings
import android.bluetooth.BluetoothProfile
import android.content.pm.PackageManager
import android.os.Build

import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.OnBackPressedCallback
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ScrollView
import android.os.Bundle
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.widget.*
import com.example.bluetoothtrackpad.views.GyroTestView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

@SuppressLint("MissingPermission")
class MainActivity : AppCompatActivity(), SensorEventListener {
    private var isFullscreen = false
    private var backPressedTime: Long = 0
    private lateinit var topBar: View

    private lateinit var sensorManager: SensorManager
    private var gyroSensor: Sensor? = null
    private var rotationSensor: Sensor? = null
    private var gyroAccumDx = 0f
    private var gyroAccumDy = 0f
    private var lastGyroTimestampNs = 0L
    private var lastRotAngles: FloatArray? = null
    private var isGyroTestActive = false
    private var isUpdatingSpinner = false
    private var currentLayoutIndex = 0
    private var customLayouts = mutableListOf<com.example.bluetoothtrackpad.models.CustomLayout>()

    private lateinit var hidManager: HidManager
    
    // Header & Drawer views
    private lateinit var drawerLayout: DrawerLayout
    private lateinit var btnMenu: ImageButton
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvDrawerStatus: TextView
    private lateinit var dotStatus: View
    private lateinit var btnInit: ImageButton
    private lateinit var btnConnect: ImageButton
    private lateinit var btnFullscreen: ImageButton
    private lateinit var btnSettings: ImageButton
    private lateinit var spinnerMode: Spinner

    // Dashboard views
    private lateinit var layoutDashboard: View
    private lateinit var tvDashboardStatusTitle: TextView
    private lateinit var tvDashboardDeviceDetails: TextView
    private lateinit var dotDashboardStatus: View
    private lateinit var ivDashboardStatusIcon: ImageView
    private lateinit var tvDashboardLogs: TextView
    private lateinit var scrollDashboardLogs: ScrollView

    // Sub-mode layouts
    private lateinit var layoutTrackpadOnly: View
    private lateinit var layoutTrackpadKeyboard: View
    private lateinit var layoutThinkpad: FrameLayout
    private lateinit var layoutMultimedia: View
    private lateinit var layoutPresentation: View
    private lateinit var layoutGamepad: FrameLayout
    private lateinit var layoutGyroTest: View
    private lateinit var layoutCustom: FrameLayout
    private lateinit var layouts: Array<View>

    // Gyro Test & Trackpad Gyro UI
    private lateinit var gyroTestView: GyroTestView
    private lateinit var tvGyroSensorType: TextView
    private lateinit var tvGyroRaw: TextView
    private lateinit var tvGyroDelta: TextView
    private lateinit var tvGyroSensLabel: TextView
    private lateinit var btnGyroToggle: Button
    private lateinit var btnGyroRecenter: Button
    private lateinit var seekGyroSensitivity: SeekBar
    private lateinit var btnGyroLeftClick: Button
    private lateinit var btnGyroRightClick: Button
    private lateinit var btnTrackpadGyroToggle: Button

    // pehla wala trackpad (sirf mouse)
    private lateinit var touchArea1: View
    private lateinit var btnLeftClick1: Button
    private lateinit var btnMiddleClick1: Button
    private lateinit var btnRightClick1: Button

    // dusra trackpad (isame keyboard bhi sath me ata hai)
    private lateinit var touchArea2: View
    private lateinit var btnLeftClick2: Button
    private lateinit var btnMiddleClick2: Button
    private lateinit var btnRightClick2: Button
    
    // ye apna naya thinkpad clit wala mode hai (mode 3)
    private lateinit var thinkpadKeyboardView: com.example.bluetoothtrackpad.views.ThinkpadKeyboardView
    
    private lateinit var gamepadView: com.example.bluetoothtrackpad.views.GamepadView
    
    private lateinit var etImmediateSend: EditText
    private lateinit var etStringSend: EditText
    private lateinit var btnSendString: Button
    private lateinit var btnClipboard: Button
    private lateinit var btnSpecialKeys: Button

    // mouse cursor ka haal chaal
    private var lastX = 0f
    private var lastY = 0f
    private var lastScrollY = 0f
    private var currentButtonsState: Byte = 0
    
    // ungliyo ka tracking (gestures)
    private var downTime = 0L
    private var isDragging = false
    private var hasMoved = false
    private var twoFingerTap = false
    private var twoFingerTapTime = 0L
    private val TAP_TIMEOUT = 250L

    private var hostDevice: BluetoothDevice? = null
    private val handler = Handler(Looper.getMainLooper())
    private val reportExecutor = Executors.newSingleThreadExecutor()
    private var hidDevice: BluetoothHidDevice? = null
    private var broadcastTimeoutRunnable: Runnable? = null

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions[Manifest.permission.BLUETOOTH_CONNECT] == true && permissions[Manifest.permission.BLUETOOTH_ADVERTISE] == true) {
                startResetAndDiscovery()
            } else {
                Toast.makeText(this, "Bluetooth permission is required", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        SettingsManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        currentLayoutIndex = savedInstanceState?.getInt("layout_index", 0) ?: 0

        topBar = findViewById(R.id.topBar)
        drawerLayout = findViewById(R.id.drawerLayout)
        btnMenu = findViewById(R.id.btnMenu)
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        tvStatus = findViewById(R.id.tvStatus)
        dotStatus = findViewById(R.id.dotStatus)
        btnInit = findViewById(R.id.btnInit)
        btnConnect = findViewById(R.id.btnConnect)
        btnFullscreen = findViewById(R.id.btnFullscreen)
        btnSettings = findViewById(R.id.btnSettings)
        spinnerMode = findViewById(R.id.spinnerMode)

        // Drawer header
        tvDrawerStatus = findViewById(R.id.tvDrawerStatus)

        // Dashboard views
        layoutDashboard = findViewById(R.id.layoutDashboard)
        tvDashboardStatusTitle = findViewById(R.id.tvDashboardStatusTitle)
        tvDashboardDeviceDetails = findViewById(R.id.tvDashboardDeviceDetails)
        dotDashboardStatus = findViewById(R.id.dotDashboardStatus)
        ivDashboardStatusIcon = findViewById(R.id.ivDashboardStatusIcon)
        tvDashboardLogs = findViewById(R.id.tvDashboardLogs)
        scrollDashboardLogs = findViewById(R.id.scrollDashboardLogs)

        // Menu drawer toggle
        btnMenu.setOnClickListener {
            if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.closeDrawer(GravityCompat.START)
            } else {
                drawerLayout.openDrawer(GravityCompat.START)
            }
        }

        // Fullscreen toggle
        btnFullscreen.setOnClickListener {
            if (isFullscreen) {
                exitFullscreen()
            } else {
                enterFullscreen()
            }
        }

        // Settings button
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        // Drawer Navigation Items
        findViewById<View>(R.id.navItemDashboard).setOnClickListener { switchLayout(0) }
        findViewById<View>(R.id.navItemTrackpad).setOnClickListener { switchLayout(1) }
        findViewById<View>(R.id.navItemKeyboard).setOnClickListener { switchLayout(2) }
        findViewById<View>(R.id.navItemThinkpad).setOnClickListener { switchLayout(3) }
        findViewById<View>(R.id.navItemGamepad).setOnClickListener { switchLayout(4) }
        findViewById<View>(R.id.navItemMedia).setOnClickListener { switchLayout(5) }
        findViewById<View>(R.id.navItemPresentation).setOnClickListener { switchLayout(6) }
        findViewById<View>(R.id.navItemGyro).setOnClickListener { switchLayout(7) }
        findViewById<View>(R.id.navItemLayoutEditor).setOnClickListener {
            drawerLayout.closeDrawers()
            startActivity(Intent(this, LayoutEditorActivity::class.java))
        }
        findViewById<View>(R.id.navItemSettings).setOnClickListener {
            drawerLayout.closeDrawers()
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        val tvNavTheme = findViewById<TextView>(R.id.tvNavTheme)
        tvNavTheme.text = if (SettingsManager.isDarkMode(this)) "Light Mode" else "Dark Mode"
        findViewById<View>(R.id.navItemTheme).setOnClickListener {
            drawerLayout.closeDrawer(GravityCompat.START, false)
            val nextDark = !SettingsManager.isDarkMode(this)
            SettingsManager.setDarkMode(this, nextDark)
            SettingsManager.applyTheme(this)
        }

        // Dashboard Hero Action Buttons
        findViewById<Button>(R.id.btnDashboardBroadcast).setOnClickListener {
            checkPermissionsAndInit()
        }
        findViewById<Button>(R.id.btnDashboardConnect).setOnClickListener {
            initializeBluetoothServices()
            showPairedDevicesDialog()
        }
        findViewById<TextView>(R.id.btnDashboardClearLogs).setOnClickListener {
            tvDashboardLogs.text = ""
        }

        // Dashboard Quick Launch Mode Cards
        findViewById<View>(R.id.cardModeTrackpad).setOnClickListener { switchLayout(1) }
        findViewById<View>(R.id.cardModeKeyboard).setOnClickListener { switchLayout(2) }
        findViewById<View>(R.id.cardModeThinkpad).setOnClickListener { switchLayout(3) }
        findViewById<View>(R.id.cardModeGamepad).setOnClickListener { switchLayout(4) }
        findViewById<View>(R.id.cardModeMedia).setOnClickListener { switchLayout(5) }
        findViewById<View>(R.id.cardModePresentation).setOnClickListener { switchLayout(6) }
        findViewById<View>(R.id.cardModeGyro).setOnClickListener { switchLayout(7) }
        findViewById<View>(R.id.cardModeLayouts).setOnClickListener {
            startActivity(Intent(this, LayoutEditorActivity::class.java))
        }

        // Back button dispatcher: drawer -> fullscreen -> dashboard -> exit
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START)
                } else if (isFullscreen) {
                    exitFullscreen()
                } else if (currentLayoutIndex != 0) {
                    switchLayout(0)
                } else {
                    if (System.currentTimeMillis() - backPressedTime < 2000) {
                        finish()
                    } else {
                        Toast.makeText(this@MainActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                        backPressedTime = System.currentTimeMillis()
                    }
                }
            }
        })

        // Content Views
        layoutTrackpadOnly = findViewById(R.id.layoutTrackpadOnly)
        layoutTrackpadKeyboard = findViewById(R.id.layoutTrackpadKeyboard)
        layoutThinkpad = findViewById(R.id.layoutThinkpad)
        layoutMultimedia = findViewById(R.id.layoutMultimedia)
        layoutPresentation = findViewById(R.id.layoutPresentation)
        layoutGamepad = findViewById(R.id.layoutGamepad) as FrameLayout
        layoutGyroTest = findViewById(R.id.layoutGyroTest)
        layoutCustom = findViewById(R.id.layoutCustom) as FrameLayout
        
        layouts = arrayOf(
            layoutDashboard,
            layoutTrackpadOnly,
            layoutTrackpadKeyboard,
            layoutThinkpad,
            layoutGamepad,
            layoutMultimedia,
            layoutPresentation,
            layoutGyroTest
        )

        spinnerMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                switchLayout(position)
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Trackpad 1 (Mouse Only)
        touchArea1 = findViewById(R.id.touchArea1)
        btnLeftClick1 = findViewById(R.id.btnLeftClick1)
        btnMiddleClick1 = findViewById(R.id.btnMiddleClick1)
        btnRightClick1 = findViewById(R.id.btnRightClick1)

        // Trackpad 2 (Trackpad + Keyboard)
        touchArea2 = findViewById(R.id.touchArea2)
        btnLeftClick2 = findViewById(R.id.btnLeftClick2)
        btnMiddleClick2 = findViewById(R.id.btnMiddleClick2)
        btnRightClick2 = findViewById(R.id.btnRightClick2)
        
        // Thinkpad Clit TrackPoint View
        layoutThinkpad = findViewById(R.id.layoutThinkpad) as FrameLayout
        val touchArea3 = findViewById<View>(R.id.touchArea3)
        thinkpadKeyboardView = com.example.bluetoothtrackpad.views.ThinkpadKeyboardView(this)
        layoutThinkpad.addView(thinkpadKeyboardView)
        
        thinkpadKeyboardView.listener = object : com.example.bluetoothtrackpad.views.ThinkpadKeyboardView.Listener {
            override fun onKeyboardReport(modifiers: Byte, keyCodes: ByteArray) {
                if (hostDevice == null) return
                val reportData = ByteArray(8)
                reportData[0] = modifiers
                System.arraycopy(keyCodes, 0, reportData, 2, 6)
                reportExecutor.execute {
                    hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), reportData)
                }
            }
            override fun onMouseReport(buttons: Byte, dx: Int, dy: Int, wheel: Int) {
                sendMouseReport(dx, dy, wheel, buttons)
            }
        }
        
        // Gamepad View
        gamepadView = com.example.bluetoothtrackpad.views.GamepadView(this)
        gamepadView.layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        layoutGamepad.addView(gamepadView)
        
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        gyroSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        gamepadView.listener = object : com.example.bluetoothtrackpad.views.GamepadView.Listener {
            override fun onGamepadReport(buttons: Short, dpad: Byte, lx: Byte, ly: Byte, lt: Byte, rx: Byte, ry: Byte, rt: Byte) {
                if (hostDevice == null) return
                
                var hatVal = 8
                val up = (dpad.toInt() and 1) != 0
                val down = (dpad.toInt() and 2) != 0
                val left = (dpad.toInt() and 4) != 0
                val right = (dpad.toInt() and 8) != 0
                if (up && right) hatVal = 1
                else if (down && right) hatVal = 3
                else if (down && left) hatVal = 5
                else if (up && left) hatVal = 7
                else if (up) hatVal = 0
                else if (right) hatVal = 2
                else if (down) hatVal = 4
                else if (left) hatVal = 6

                val reportData = ByteArray(9)
                reportData[0] = (buttons.toInt() and 0xFF).toByte()
                reportData[1] = ((buttons.toInt() shr 8) and 0xFF).toByte()
                reportData[2] = hatVal.toByte()
                reportData[3] = lx
                reportData[4] = ly
                reportData[5] = lt
                reportData[6] = rt
                reportData[7] = rx
                reportData[8] = ry

                reportExecutor.execute {
                    hidDevice?.sendReport(hostDevice, HidUtils.XINPUT_REPORT_ID.toInt(), reportData)
                }
            }
        }

        etImmediateSend = findViewById(R.id.etImmediateSend)
        etStringSend = findViewById(R.id.etStringSend)
        btnSendString = findViewById(R.id.btnSendString)
        btnClipboard = findViewById(R.id.btnClipboard)
        btnSpecialKeys = findViewById(R.id.btnSpecialKeys)

        btnInit.setOnClickListener {
            checkPermissionsAndInit()
        }

        btnConnect.setOnClickListener {
            initializeBluetoothServices()
            showPairedDevicesDialog()
        }

        setupTrackpad(touchArea1)
        setupTrackpad(touchArea2)
        if (touchArea3 != null) {
            setupTrackpad(touchArea3)
        }
        setupGyroTest()
        setupButtons()
        setupMultimedia()
        setupPresentation()
        setupKeyboardInputs()
        setupImmediateInput(etImmediateSend)
    }

    private fun showPairedDevicesDialog() {
        val bluetoothAdapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter == null) {
            Toast.makeText(this, "Bluetooth not supported", Toast.LENGTH_SHORT).show()
            return
        }
        
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Bluetooth permission required", Toast.LENGTH_SHORT).show()
            return
        }

        val bondedDevices = bluetoothAdapter.bondedDevices?.toList() ?: emptyList()
        if (bondedDevices.isEmpty()) {
            Toast.makeText(this, "No paired devices found", Toast.LENGTH_SHORT).show()
            return
        }

        val deviceNames = bondedDevices.map { it.name ?: it.address }.toTypedArray()
        
        android.app.AlertDialog.Builder(this)
            .setTitle("Connect to Paired PC")
            .setItems(deviceNames) { _, which ->
                val device = bondedDevices[which]
                val currentHid = hidDevice ?: hidManager.getHidDevice()
                if (currentHid != null) {
                    try {
                        updateStatus("Connecting...", "Target: ${device.name ?: device.address}")
                        val success = currentHid.connect(device)
                        if (!success) {
                            Toast.makeText(this, "Failed. Try connecting from PC or Android Bluetooth Settings.", Toast.LENGTH_LONG).show()
                            logEvent("Connect request failed to start")
                        }
                    } catch (e: SecurityException) {
                        Toast.makeText(this, "Android restricts this. Connect from PC or Android Bluetooth Settings instead.", Toast.LENGTH_LONG).show()
                        logEvent("SecurityException connecting to device: ${e.message}")
                    } catch (e: Exception) {
                        Toast.makeText(this, "Failed to connect: ${e.message}", Toast.LENGTH_SHORT).show()
                        logEvent("Error connecting: ${e.message}")
                    }
                } else {
                    Toast.makeText(this, "HID Profile not ready. Broadcast first.", Toast.LENGTH_SHORT).show()
                    logEvent("HID Profile not ready. Tap Broadcast first.")
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun switchLayout(index: Int) {
        currentLayoutIndex = index
        drawerLayout.closeDrawers()
        
        if (index < layouts.size) {
            for (i in layouts.indices) {
                layouts[i].visibility = if (i == index) View.VISIBLE else View.GONE
            }
            layoutCustom.visibility = View.GONE
        } else {
            for (view in layouts) {
                view.visibility = View.GONE
            }
            layoutCustom.visibility = View.VISIBLE
            
            // Render custom layout dynamically
            layoutCustom.removeAllViews()
            val customIdx = index - layouts.size
            if (customIdx < customLayouts.size) {
                val conf = customLayouts[customIdx]
                val renderer = com.example.bluetoothtrackpad.views.CustomLayoutRenderer(this, conf, object : com.example.bluetoothtrackpad.views.CustomLayoutRenderer.Listener {
                    override fun onMacroTriggered(keycodes: List<Byte>) {
                        for (k in keycodes) {
                            sendKeyboardReport(0, k)
                            Thread.sleep(10)
                            sendKeyboardReport(0, 0)
                            Thread.sleep(10)
                        }
                    }
                })
                layoutCustom.addView(renderer)
                tvHeaderTitle.text = conf.name
                requestedOrientation = if (conf.isLandscape) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                return
            }
        }

        // Update Header Title
        tvHeaderTitle.text = when (index) {
            0 -> "Home"
            1 -> "Trackpad"
            2 -> "Keyboard"
            3 -> "ThinkPad"
            4 -> "Gamepad"
            5 -> "Media"
            6 -> "Slides"
            7 -> "Gyro"
            else -> "Custom"
        }

        gyroAccumDx = 0f
        gyroAccumDy = 0f
        lastGyroTimestampNs = 0L
        lastRotAngles = null
        if (index == 7) {
            isGyroTestActive = true
            gyroTestView.isPointerActive = true
        }
        updateGyroToggleUi()
        
        // Force Landscape for Gamepad (mode index 4)
        if (index == 4) {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupMultimedia() {
        findViewById<Button>(R.id.btnVolumeDown)?.setOnClickListener { sendConsumerReport(0x00EA) }
        findViewById<Button>(R.id.btnVolumeUp)?.setOnClickListener { sendConsumerReport(0x00E9) }
        findViewById<Button>(R.id.btnMute)?.setOnClickListener { sendConsumerReport(0x00E2) }
        findViewById<Button>(R.id.btnPrevTrack)?.setOnClickListener { sendConsumerReport(0x00B6) }
        findViewById<Button>(R.id.btnNextTrack)?.setOnClickListener { sendConsumerReport(0x00B5) }
        findViewById<Button>(R.id.btnPlayPause)?.setOnClickListener { sendConsumerReport(0x00CD) }
    }

    private fun setupPresentation() {
        findViewById<Button>(R.id.btnStartPresentation)?.setOnClickListener {
            // F5 - Start Slideshow
            if (hostDevice == null) return@setOnClickListener
            val reportData = ByteArray(8)
            reportData[2] = 0x3E.toByte()
            reportExecutor.execute {
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), reportData)
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), ByteArray(8))
            }
        }
        findViewById<Button>(R.id.btnBlackScreen)?.setOnClickListener {
            // 'B' key (0x05) - Blank Screen
            sendKeyboardReport(0, 0x05)
            Thread {
                Thread.sleep(10)
                sendKeyboardReport(0, 0)
            }.start()
        }
        findViewById<Button>(R.id.btnPrevSlide)?.setOnClickListener {
            if (hostDevice == null) return@setOnClickListener
            val reportData = ByteArray(8)
            reportData[2] = 0x50.toByte() // Left Arrow
            reportExecutor.execute {
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), reportData)
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), ByteArray(8))
            }
        }
        findViewById<Button>(R.id.btnNextSlide)?.setOnClickListener {
            if (hostDevice == null) return@setOnClickListener
            val reportData = ByteArray(8)
            reportData[2] = 0x4F.toByte() // Right Arrow
            reportExecutor.execute {
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), reportData)
                hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), ByteArray(8))
            }
        }
    }

    private fun setupButtons() {
        val buttonTouchListener = View.OnTouchListener { v, event ->
            val buttonMask = when (v.id) {
                R.id.btnLeftClick1, R.id.btnLeftClick2, R.id.btnGyroLeftClick -> 1.toByte()
                R.id.btnRightClick1, R.id.btnRightClick2, R.id.btnGyroRightClick -> 2.toByte()
                R.id.btnMiddleClick1, R.id.btnMiddleClick2 -> 4.toByte()
                else -> 0.toByte()
            }

            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    currentButtonsState = (currentButtonsState.toInt() or buttonMask.toInt()).toByte()
                    sendMouseReport(0, 0, 0)
                    v.isPressed = true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    currentButtonsState = (currentButtonsState.toInt() and buttonMask.toInt().inv()).toByte()
                    sendMouseReport(0, 0, 0)
                    v.isPressed = false
                }
            }
            true
        }

        btnLeftClick1.setOnTouchListener(buttonTouchListener)
        btnRightClick1.setOnTouchListener(buttonTouchListener)
        btnMiddleClick1.setOnTouchListener(buttonTouchListener)
        
        btnLeftClick2.setOnTouchListener(buttonTouchListener)
        btnRightClick2.setOnTouchListener(buttonTouchListener)
        btnMiddleClick2.setOnTouchListener(buttonTouchListener)

        btnGyroLeftClick.setOnTouchListener(buttonTouchListener)
        btnGyroRightClick.setOnTouchListener(buttonTouchListener)
    }

    private fun setupGyroTest() {
        btnTrackpadGyroToggle = findViewById(R.id.btnTrackpadGyroToggle)
        gyroTestView = findViewById(R.id.gyroTestView)
        tvGyroSensorType = findViewById(R.id.tvGyroSensorType)
        tvGyroRaw = findViewById(R.id.tvGyroRaw)
        tvGyroDelta = findViewById(R.id.tvGyroDelta)
        tvGyroSensLabel = findViewById(R.id.tvGyroSensLabel)
        btnGyroToggle = findViewById(R.id.btnGyroToggle)
        btnGyroRecenter = findViewById(R.id.btnGyroRecenter)
        seekGyroSensitivity = findViewById(R.id.seekGyroSensitivity)
        btnGyroLeftClick = findViewById(R.id.btnGyroLeftClick)
        btnGyroRightClick = findViewById(R.id.btnGyroRightClick)

        tvGyroSensorType.text = when {
            gyroSensor != null -> "Sensor: Gyroscope"
            rotationSensor != null -> "Sensor: Rotation Vector"
            else -> "Sensor: Unavailable"
        }

        btnTrackpadGyroToggle.setOnClickListener {
            val next = !SettingsManager.isGyroEnabled(this, 1)
            SettingsManager.setGyroEnabled(this, 1, next)
            SettingsManager.setGyroEnabled(this, -1, next)
            gyroAccumDx = 0f
            gyroAccumDy = 0f
            lastGyroTimestampNs = 0L
            lastRotAngles = null
            updateGyroToggleUi()
        }

        btnGyroToggle.setOnClickListener {
            isGyroTestActive = !isGyroTestActive
            gyroTestView.isPointerActive = isGyroTestActive
            gyroAccumDx = 0f
            gyroAccumDy = 0f
            lastGyroTimestampNs = 0L
            lastRotAngles = null
            updateGyroToggleUi()
        }

        btnGyroRecenter.setOnClickListener {
            gyroAccumDx = 0f
            gyroAccumDy = 0f
            gyroTestView.recenter()
            val (px, py) = gyroTestView.getPosition()
            tvGyroDelta.text = "HID dX:0 dY:0 | Pos:($px, $py)"
        }

        val initialSens = SettingsManager.getSensitivity(this, -1).coerceIn(10, 100)
        seekGyroSensitivity.progress = initialSens
        tvGyroSensLabel.text = "Gain: $initialSens"
        seekGyroSensitivity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val clamped = progress.coerceAtLeast(10)
                tvGyroSensLabel.text = "Gain: $clamped"
                if (fromUser) {
                    SettingsManager.setSensitivity(this@MainActivity, -1, clamped)
                    SettingsManager.setSensitivity(this@MainActivity, 1, clamped)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        updateGyroToggleUi()
    }

    private fun updateGyroToggleUi() {
        if (!::btnTrackpadGyroToggle.isInitialized) return
        val trackpadGyroOn = SettingsManager.isGyroEnabled(this, 1)
        btnTrackpadGyroToggle.text = if (trackpadGyroOn) "Gyro: On" else "Gyro: Off"
        btnTrackpadGyroToggle.setTextColor(
            ContextCompat.getColor(this, if (trackpadGyroOn) R.color.accent_green_text else R.color.text_secondary)
        )

        if (::btnGyroToggle.isInitialized) {
            btnGyroToggle.text = if (isGyroTestActive) "Active" else "Paused"
            btnGyroToggle.setBackgroundResource(
                if (isGyroTestActive) R.drawable.bg_btn_primary else R.drawable.bg_btn_secondary
            )
            btnGyroToggle.setTextColor(
                ContextCompat.getColor(this, if (isGyroTestActive) R.color.text_on_accent else R.color.accent_red)
            )
        }
    }

    private fun setupImmediateInput(editText: EditText) {
        editText.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                sendKeyboardReport(0, 0x2A) // delete maro bhai
                Thread {
                    Thread.sleep(10)
                    sendKeyboardReport(0, 0)
                }.start()
                return@setOnKeyListener true
            }
            false
        }

        var isClearing = false
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (isClearing) return
                if (count > 0 && s != null) {
                    val char = s[start + count - 1]
                    sendChar(char)
                }
            }
            override fun afterTextChanged(s: Editable?) {
                if (isClearing) return
                if (s != null && s.isNotEmpty()) {
                    isClearing = true
                    s.clear()
                    isClearing = false
                }
            }
        })
    }

    private fun setupKeyboardInputs() {
        btnSendString.setOnClickListener {
            val text = etStringSend.text.toString()
            if (text.isNotEmpty()) {
                Thread {
                    for (char in text) {
                        sendChar(char)
                        Thread.sleep(20) // thoda sabar karo PC hang na ho jaye
                    }
                    runOnUiThread { etStringSend.text.clear() }
                }.start()
            }
        }
        
        btnSpecialKeys.setOnClickListener {
            val specialKeys = arrayOf("Escape", "Enter", "Tab", "Backspace", "Space", "F1", "F2", "F3", "F4", "F5", "F12")
            val keyCodes = byteArrayOf(0x29, 0x28, 0x2B, 0x2A, 0x2C, 0x3A, 0x3B, 0x3C, 0x3D, 0x3E, 0x45)
            
            android.app.AlertDialog.Builder(this)
                .setTitle("Special Keys")
                .setItems(specialKeys) { _, which ->
                    sendKeyboardReport(0, keyCodes[which])
                    // button chhodo varna dab ke reh jayega
                    Thread {
                        Thread.sleep(10)
                        sendKeyboardReport(0, 0)
                    }.start()
                }
                .show()
        }
        
        btnClipboard.setOnClickListener {
            val clipboardManager = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            if (clipboardManager.hasPrimaryClip()) {
                val text = clipboardManager.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                if (text.isNotEmpty()) {
                    Thread {
                        for (char in text) {
                            sendChar(char)
                            Thread.sleep(20)
                        }
                    }.start()
                }
            }
        }
    }

    private fun sendChar(char: Char) {
        val mapping = HidUtils.charToHid(char)
        if (mapping != null) {
            sendKeyboardReport(mapping.first, mapping.second)
            // halka sa ruk ke button chhod do pc ko register karne do
            Thread.sleep(10)
            sendKeyboardReport(0, 0)
        }
    }


    private fun logEvent(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val logEntry = "[$time] $msg\n"
        runOnUiThread {
            if (::tvDashboardLogs.isInitialized) {
                tvDashboardLogs.append(logEntry)
                scrollDashboardLogs.post {
                    scrollDashboardLogs.fullScroll(View.FOCUS_DOWN)
                }
            }
        }
    }

    private fun updateStatus(
        status: String,
        details: String? = null,
        isConnected: Boolean = false,
        isBroadcasting: Boolean = false
    ) {
        runOnUiThread {
            if (::tvStatus.isInitialized) tvStatus.text = status
            if (::tvDrawerStatus.isInitialized) tvDrawerStatus.text = status
            if (::tvDashboardStatusTitle.isInitialized) tvDashboardStatusTitle.text = status
            if (::tvDashboardDeviceDetails.isInitialized) {
                if (!details.isNullOrBlank()) {
                    tvDashboardDeviceDetails.text = details
                    tvDashboardDeviceDetails.visibility = View.VISIBLE
                } else {
                    tvDashboardDeviceDetails.visibility = View.GONE
                }
            }

            val dotRes = when {
                isConnected -> R.drawable.dot_connected
                isBroadcasting -> R.drawable.dot_broadcasting
                else -> R.drawable.dot_disconnected
            }
            if (::dotStatus.isInitialized) dotStatus.setBackgroundResource(dotRes)
            if (::dotDashboardStatus.isInitialized) dotDashboardStatus.setBackgroundResource(dotRes)

            val tintColor = ContextCompat.getColor(
                this,
                when {
                    isConnected -> R.color.accent_green
                    isBroadcasting -> R.color.accent_amber
                    else -> R.color.accent_red
                }
            )
            if (::ivDashboardStatusIcon.isInitialized) ivDashboardStatusIcon.setColorFilter(tintColor)
        }
        logEvent(if (details != null) "$status: $details" else status)
    }

    private fun enterFullscreen() {
        isFullscreen = true
        topBar.visibility = View.GONE
        btnFullscreen.setImageResource(R.drawable.ic_fullscreen_exit)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, topBar).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private fun exitFullscreen() {
        isFullscreen = false
        topBar.visibility = View.VISIBLE
        btnFullscreen.setImageResource(R.drawable.ic_fullscreen)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        WindowInsetsControllerCompat(window, topBar).show(WindowInsetsCompat.Type.systemBars())
    }

    private fun checkPermissionsAndInit() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val permissionsToRequest = mutableListOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            val missingBt = arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_ADVERTISE
            ).any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }

            if (!missingBt) {
                startResetAndDiscovery()
            } else {
                requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
            }
        } else {
            startResetAndDiscovery()
        }
    }

    private fun startResetAndDiscovery() {
        val btManager = getSystemService(android.content.Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
        val adapter = btManager?.adapter ?: BluetoothAdapter.getDefaultAdapter()
        if (adapter == null) {
            Toast.makeText(this, "Bluetooth unsupported", Toast.LENGTH_SHORT).show()
            return
        }
        if (!adapter.isEnabled) {
            updateStatus("BT Off", "Enable Bluetooth")
            startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            return
        }

        // Only register if not already registered; avoid deprecated disable/enable race on Android 13+
        val forceReRegister = ::hidManager.isInitialized && !hidManager.isAppRegistered
        initializeBluetoothServices(force = forceReRegister)
        startDiscovery()
    }

    private fun startDiscovery() {
        initializeBluetoothServices()
        hidManager.startDiscovery()
        updateStatus("Broadcasting", null, isBroadcasting = true)

        broadcastTimeoutRunnable?.let { handler.removeCallbacks(it) }
        broadcastTimeoutRunnable = Runnable {
            if (hostDevice == null) {
                updateStatus("Timed out", null)
                Toast.makeText(this, "Timed out", Toast.LENGTH_SHORT).show()
            }
        }
        handler.postDelayed(broadcastTimeoutRunnable!!, 360000)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupTrackpad(view: View) {
        view.setOnTouchListener { _, event ->
            handleTrackpadTouch(event)
            true
        }
    }

    private val longPressRunnable = Runnable {
        if (!hasMoved) {
            isDragging = true
            currentButtonsState = (currentButtonsState.toInt() or 1).toByte()
            sendMouseReport(0, 0, 0)
        }
    }

    private fun handleTrackpadTouch(event: MotionEvent) {
        val pointerCount = event.pointerCount
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
                downTime = System.currentTimeMillis()
                hasMoved = false
                twoFingerTap = false
                
                // agar 300ms tak chipak ke betha hai bina hile toh drag chalu (left click hold)
                handler.postDelayed(longPressRunnable, 300)
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (pointerCount == 2) {
                    lastScrollY = event.getY(0) / 2 + event.getY(1) / 2
                    twoFingerTap = true
                    twoFingerTapTime = System.currentTimeMillis()
                    handler.removeCallbacks(longPressRunnable)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (pointerCount == 1) {
                    val dx = (event.x - lastX).toInt()
                    val dy = (event.y - lastY).toInt()

                    if (dx != 0 || dy != 0) {
                        if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
                            hasMoved = true
                            handler.removeCallbacks(longPressRunnable)
                        }
                        sendMouseReport(dx, dy, 0)
                    }
                    lastX = event.x
                    lastY = event.y
                } else if (pointerCount >= 2) {
                    val currentScrollY = event.getY(0) / 2 + event.getY(1) / 2
                    val rawDy = (currentScrollY - lastScrollY).toInt()
                    
                    val scrollSensitivity = 10 
                    if (Math.abs(rawDy) > scrollSensitivity) {
                        twoFingerTap = false // galti se tap chalu ho gya scroll me toh band kro
                        val wheel = -rawDy / scrollSensitivity
                        sendMouseReport(0, 0, wheel)
                        lastScrollY = currentScrollY
                    }
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (pointerCount == 2 && twoFingerTap) {
                    if (System.currentTimeMillis() - twoFingerTapTime < TAP_TIMEOUT) {
                        // right click marne ka signal bhejo
                        sendMouseReport(0, 0, 0, 2.toByte())
                        handler.postDelayed({ sendMouseReport(0, 0, 0, 0.toByte()) }, 50)
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                val upTime = System.currentTimeMillis()
                
                if (isDragging) {
                    isDragging = false
                    currentButtonsState = (currentButtonsState.toInt() and 1.inv()).toByte()
                    sendMouseReport(0, 0, 0)
                } else if (!hasMoved && pointerCount == 1 && (upTime - downTime) < TAP_TIMEOUT) {
                    // ek tap hua hai, left click daba ke hata lo 
                    sendMouseReport(0, 0, 0, 1.toByte())
                    handler.postDelayed({ sendMouseReport(0, 0, 0, 0.toByte()) }, 50)
                }
            }
        }
    }
    private fun sendConsumerReport(usageId: Int) {
        if (hostDevice == null) return
        val reportData = ByteArray(2)
        reportData[0] = (usageId and 0xFF).toByte()
        reportData[1] = ((usageId shr 8) and 0xFF).toByte()
        reportExecutor.execute {
            hidDevice?.sendReport(hostDevice, HidUtils.CONSUMER_REPORT_ID.toInt(), reportData)
            val releaseData = ByteArray(2)
            hidDevice?.sendReport(hostDevice, HidUtils.CONSUMER_REPORT_ID.toInt(), releaseData)
        }
    }


    private fun sendMouseReport(dx: Int, dy: Int, wheel: Int, buttonOverride: Byte? = null) {
        if (hostDevice == null) return
        val clampedDx = dx.coerceIn(-127, 127).toByte()
        val clampedDy = dy.coerceIn(-127, 127).toByte()
        val clampedWheel = wheel.coerceIn(-127, 127).toByte()
        
        val buttons = buttonOverride ?: currentButtonsState
        val reportData = byteArrayOf(buttons, clampedDx, clampedDy, clampedWheel)
        
        reportExecutor.execute {
            hidDevice?.sendReport(hostDevice, HidUtils.MOUSE_REPORT_ID.toInt(), reportData)
        }
    }

    private fun sendKeyboardReport(modifier: Byte, keycode: Byte) {
        if (hostDevice == null) return
        val reportData = byteArrayOf(modifier, 0, keycode, 0, 0, 0, 0, 0)
        reportExecutor.execute {
            hidDevice?.sendReport(hostDevice, HidUtils.KEYBOARD_REPORT_ID.toInt(), reportData)
        }
    }
    

    override fun onResume() {
        super.onResume()
        val activeSensor = gyroSensor ?: rotationSensor
        activeSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        lastGyroTimestampNs = 0L
        lastRotAngles = null
        val savedLayout = currentLayoutIndex
        
        // Update Trackpad button position
        val trackpadLayout = findViewById<LinearLayout>(R.id.layoutTrackpadOnly)
        val buttonsContainer = findViewById<LinearLayout>(R.id.trackpadButtonsContainer1)
        if (trackpadLayout != null && buttonsContainer != null) {
            val btnPos = SettingsManager.getTrackpadButtonPosition(this)
            trackpadLayout.removeView(buttonsContainer)
            if (btnPos == "Top") {
                trackpadLayout.addView(buttonsContainer, 0)
            } else {
                trackpadLayout.addView(buttonsContainer) // adds to the end
            }
        }
        
        // Refresh Spinner
        customLayouts = LayoutManager.getLayouts(this)
        val defaultOptions = resources.getStringArray(R.array.mode_array).toList()
        val allOptions = defaultOptions + customLayouts.map { it.name }
        
        val spinnerMode: android.widget.Spinner = findViewById(R.id.spinnerMode)
        val adapter = android.widget.ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, allOptions)
        
        isUpdatingSpinner = true
        spinnerMode.adapter = adapter
        spinnerMode.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!isUpdatingSpinner) {
                    switchLayout(position)
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        val targetLayout = if (savedLayout in allOptions.indices) savedLayout else 0
        spinnerMode.setSelection(targetLayout)
        isUpdatingSpinner = false
        switchLayout(targetLayout)

        if (::seekGyroSensitivity.isInitialized) {
            val sens = SettingsManager.getSensitivity(this, -1).coerceIn(10, 100)
            seekGyroSensitivity.progress = sens
            tvGyroSensLabel.text = "Gain: $sens"
        }
        updateGyroToggleUi()
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        lastGyroTimestampNs = 0L
        lastRotAngles = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        val isTestMode = currentLayoutIndex == 7
        val shouldMoveHid = if (isTestMode) {
            isGyroTestActive
        } else {
            SettingsManager.isGyroEnabled(this, currentLayoutIndex)
        }

        if (!isTestMode && !shouldMoveHid) return

        var wx = 0f
        var wy = 0f
        var wz = 0f
        val dt = if (lastGyroTimestampNs > 0L) {
            ((event.timestamp - lastGyroTimestampNs) / 1_000_000_000f).coerceIn(0.002f, 0.05f)
        } else {
            0.01f
        }
        lastGyroTimestampNs = event.timestamp

        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                wx = event.values[0]
                wy = event.values[1]
                wz = event.values[2]
            }
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                val rotMatrix = FloatArray(9)
                val orientation = FloatArray(3)
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
                SensorManager.getOrientation(rotMatrix, orientation)
                val prev = lastRotAngles
                lastRotAngles = orientation.clone()
                if (prev == null) return
                var dAzimuth = orientation[0] - prev[0]
                if (dAzimuth > Math.PI) dAzimuth -= (2.0 * Math.PI).toFloat()
                if (dAzimuth < -Math.PI) dAzimuth += (2.0 * Math.PI).toFloat()
                wz = -dAzimuth / dt
                wx = -(orientation[1] - prev[1]) / dt
                wy = -(orientation[2] - prev[2]) / dt
            }
            else -> return
        }

        if (isTestMode && ::tvGyroRaw.isInitialized) {
            tvGyroRaw.text = String.format(Locale.US, "Raw  X:%+.2f  Y:%+.2f  Z:%+.2f", wx, wy, wz)
        }

        if (!shouldMoveHid) {
            gyroAccumDx = 0f
            gyroAccumDy = 0f
            return
        }

        val sensitivity = if (isTestMode) {
            SettingsManager.getSensitivity(this, -1)
        } else {
            SettingsManager.getSensitivity(this, currentLayoutIndex)
        }
        val scale = (sensitivity / 50f) * 900f

        @Suppress("DEPRECATION")
        val displayRot = windowManager.defaultDisplay?.rotation ?: Surface.ROTATION_0
        val rawVx: Float
        val rawVy: Float
        if (currentLayoutIndex == 4 || displayRot == Surface.ROTATION_90) {
            rawVx = -(wx * 0.7f + wz * 0.7f)
            rawVy = wy
        } else if (displayRot == Surface.ROTATION_270) {
            rawVx = (wx * 0.7f - wz * 0.7f)
            rawVy = -wy
        } else {
            // Portrait: clockwise yaw right produces negative Y (upright) and negative Z (flat)
            rawVx = -(wy * 0.75f + wz * 0.75f)
            rawVy = -wx
        }

        val deadzone = 0.025f
        val cleanVx = if (Math.abs(rawVx) < deadzone) 0f else rawVx
        val cleanVy = if (Math.abs(rawVy) < deadzone) 0f else rawVy

        val dxFloat = cleanVx * dt * scale
        val dyFloat = cleanVy * dt * scale

        if (isTestMode && ::gyroTestView.isInitialized && (dxFloat != 0f || dyFloat != 0f)) {
            gyroTestView.movePointer(dxFloat * 0.45f, dyFloat * 0.45f)
        }

        gyroAccumDx += dxFloat
        gyroAccumDy += dyFloat

        val sendDx = gyroAccumDx.toInt()
        val sendDy = gyroAccumDy.toInt()

        if (sendDx != 0 || sendDy != 0) {
            gyroAccumDx -= sendDx
            gyroAccumDy -= sendDy
            if (isTestMode && ::tvGyroDelta.isInitialized) {
                val (px, py) = gyroTestView.getPosition()
                tvGyroDelta.text = String.format(Locale.US, "HID dX:%+d dY:%+d | Pos:(%d, %d)", sendDx, sendDy, px, py)
            }
            sendMouseReport(sendDx, sendDy, 0, null)
        } else if (isTestMode && ::tvGyroDelta.isInitialized && (dxFloat != 0f || dyFloat != 0f)) {
            val (px, py) = gyroTestView.getPosition()
            tvGyroDelta.text = String.format(Locale.US, "HID dX:0 dY:0 | Pos:(%d, %d)", px, py)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("layout_index", currentLayoutIndex)
    }

    override fun onDestroy() {
        super.onDestroy()
        reportExecutor.shutdown()
        broadcastTimeoutRunnable?.let { handler.removeCallbacks(it) }
        if (!isChangingConfigurations && hostDevice == null && ::hidManager.isInitialized) {
            hidManager.shutdown()
            stopService(Intent(this, HidService::class.java))
        }
    }
    private fun sendXInputGamepadReport(
        lx: Int = 32768, ly: Int = 32768, rx: Int = 32768, ry: Int = 32768,
        l2: Int = 0, r2: Int = 0, hat: Int = 0,
        btnA: Boolean = false, btnB: Boolean = false, btnX: Boolean = false, btnY: Boolean = false,
        btnLB: Boolean = false, btnRB: Boolean = false, btnView: Boolean = false, btnMenu: Boolean = false,
        btnL3: Boolean = false, btnR3: Boolean = false, btnGuide: Boolean = false
    ) {
        if (hostDevice == null) return
        val report = ByteArray(15)
        report[0] = (lx and 0xFF).toByte()
        report[1] = ((lx shr 8) and 0xFF).toByte()
        report[2] = (ly and 0xFF).toByte()
        report[3] = ((ly shr 8) and 0xFF).toByte()
        report[4] = (rx and 0xFF).toByte()
        report[5] = ((rx shr 8) and 0xFF).toByte()
        report[6] = (ry and 0xFF).toByte()
        report[7] = ((ry shr 8) and 0xFF).toByte()
        report[8] = (l2 and 0xFF).toByte()
        report[9] = ((l2 shr 8) and 0x03).toByte()
        report[10] = (r2 and 0xFF).toByte()
        report[11] = ((r2 shr 8) and 0x03).toByte()
        report[12] = (hat and 0x0F).toByte()
        var b1 = 0
        if (btnA) b1 = b1 or 1
        if (btnB) b1 = b1 or 2
        if (btnX) b1 = b1 or 4
        if (btnY) b1 = b1 or 8
        if (btnLB) b1 = b1 or 16
        if (btnRB) b1 = b1 or 32
        if (btnView) b1 = b1 or 64
        if (btnMenu) b1 = b1 or 128
        report[13] = b1.toByte()
        var b2 = 0
        if (btnL3) b2 = b2 or 1
        if (btnR3) b2 = b2 or 2
        report[14] = b2.toByte()
        try {
            hidDevice?.sendReport(hostDevice, HidUtils.XINPUT_REPORT_ID.toInt(), report)
            
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun initializeBluetoothServices(force: Boolean = false) {
        val sdpSettings = BluetoothHidDeviceAppSdpSettings(
            "Bluetooth Gamepad & Trackpad",
            "Virtual Gamepad, Mouse and Keyboard",
            "Google DeepMind",
            0xC8.toByte(), // Combo Keyboard (0x80) + Pointing (0x40) + Gamepad (0x08)
            HidUtils.COMPOSITE_HID_DESCRIPTOR
        )

        val serviceIntent = Intent(this, HidService::class.java)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
        
        hidManager = HidManager.getInstance(this)
        val callback = object : BluetoothHidDevice.Callback() {
            override fun onConnectionStateChanged(device: BluetoothDevice?, state: Int) {
                super.onConnectionStateChanged(device, state)
                runOnUiThread {
                    if (state == BluetoothProfile.STATE_CONNECTED) {
                        hostDevice = device
                        hidDevice = hidManager.getHidDevice()
                        updateStatus("Connected", device?.name ?: device?.address ?: "Host PC", isConnected = true)
                        broadcastTimeoutRunnable?.let { handler.removeCallbacks(it) }
                        
                        // Save last connected device MAC
                        device?.address?.let { mac ->
                            getSharedPreferences("BluetoothApp", android.content.Context.MODE_PRIVATE)
                                .edit()
                                .putString("last_device_mac", mac)
                                .apply()
                        }
                    } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                        hostDevice = null
                        updateStatus("Disconnected", null)
                    }
                }
            }
            
            override fun onAppStatusChanged(pluggedDevice: BluetoothDevice?, registered: Boolean) {
                super.onAppStatusChanged(pluggedDevice, registered)
                runOnUiThread {
                    if (registered) {
                        hidDevice = hidManager.getHidDevice()
                        logEvent("HID Ready")
                        android.util.Log.d("HID", "App Registered Successfully")
                    } else {
                        updateStatus("HID Error", null)
                        android.util.Log.e("HID", "App Registration Failed! Descriptor might be invalid or occupied.")
                    }
                }
            }
        }

        if (force) {
            hidManager.reinitialize(sdpSettings, callback)
        } else {
            hidManager.initialize(sdpSettings, callback)
        }
    }
}
