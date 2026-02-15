package com.echoes.glass.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.echoes.glass.BuildConfig
import com.echoes.glass.R
import com.echoes.glass.core.CameraService
import com.echoes.glass.core.EchoSensorManager
import com.echoes.glass.core.NetworkManager
import com.echoes.glass.utils.Utils
import androidx.camera.view.PreviewView

/**
 * MainActivity — Entry point of the Echoes AR companion.
 *
 * Orchestrates:
 * 1. Camera preview (CameraService)
 * 2. Head stability detection (EchoSensorManager)
 * 3. Server communication (NetworkManager)
 * 4. AR overlay display (HUDOverlay)
 *
 * Interaction flow:
 *   User looks at something → head stays still 2s → frame captured →
 *   sent to server → AI narrative returned → displayed as subtitle
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "EchoesMain"
    }

    // Core modules
    private lateinit var cameraService: CameraService
    private lateinit var sensorManager: EchoSensorManager
    private val networkManager = NetworkManager()

    // UI elements
    private lateinit var previewView: PreviewView
    private lateinit var hudOverlay: HUDOverlay

    // Main thread handler for UI updates
    private val mainHandler = Handler(Looper.getMainLooper())

    // Prevent spamming captures
    private var isProcessing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Bind views
        previewView = findViewById(R.id.preview_view)
        hudOverlay = findViewById(R.id.hud_overlay)

        // Check permissions
        if (!Utils.hasAllPermissions(this)) {
            Utils.requestPermissions(this)
        } else {
            initializeModules()
        }
    }

    /**
     * Initialize all core modules after permissions are granted.
     */
    private fun initializeModules() {
        // 1. Camera
        cameraService = CameraService(this)
        cameraService.startCamera(previewView) {
            Log.i(TAG, "📷 Camera ready")
            mainHandler.post {
                hudOverlay.subtitleText = "Camera ready — Look at something..."
            }
        }

        // 2. Sensor (gaze detection)
        sensorManager = EchoSensorManager(this)
        sensorManager.onGazeDetected = {
            onGazeTriggered()
        }
        sensorManager.start()

        // 3. Network
        setupNetworkCallbacks()
        connectToServer()

        Log.i(TAG, "✅ All modules initialized")
    }

    /**
     * Configure network manager callbacks.
     */
    private fun setupNetworkCallbacks() {
        networkManager.onConnected = {
            mainHandler.post {
                hudOverlay.isServerConnected = true
                hudOverlay.statusText = "Connected"
                hudOverlay.subtitleText = "Connected to Echoes AI ✨"
            }
        }

        networkManager.onDisconnected = { reason ->
            mainHandler.post {
                hudOverlay.isServerConnected = false
                hudOverlay.statusText = "Disconnected"
                hudOverlay.subtitleText = "Server disconnected: $reason"
            }
            // Auto-reconnect after 5s
            mainHandler.postDelayed({ connectToServer() }, 5000)
        }

        networkManager.onResultReceived = { text ->
            mainHandler.post {
                isProcessing = false
                hudOverlay.isGazeActive = false
                hudOverlay.subtitleText = text
                sensorManager.resetTrigger()
            }
        }

        networkManager.onError = { error ->
            mainHandler.post {
                isProcessing = false
                hudOverlay.isGazeActive = false
                hudOverlay.subtitleText = "Error: $error"
                sensorManager.resetTrigger()
            }
        }
    }

    /**
     * Connect to the Echoes server.
     */
    private fun connectToServer() {
        val serverUrl = BuildConfig.WS_SERVER_URL
        Log.i(TAG, "🔌 Connecting to $serverUrl")
        networkManager.connect(serverUrl)
    }

    /**
     * Called when gaze detection triggers (head stable for 2s).
     */
    private fun onGazeTriggered() {
        if (isProcessing) return
        isProcessing = true

        mainHandler.post {
            hudOverlay.isGazeActive = true
            hudOverlay.subtitleText = "Analyzing... 🔍"
        }

        // Capture and send frame
        cameraService.captureFrame { bitmap ->
            if (bitmap != null) {
                Log.i(TAG, "📸 Frame captured, sending to server...")
                networkManager.sendFrame(bitmap)
            } else {
                mainHandler.post {
                    isProcessing = false
                    hudOverlay.isGazeActive = false
                    hudOverlay.subtitleText = "Capture failed, try again"
                    sensorManager.resetTrigger()
                }
            }
        }
    }

    // --- Lifecycle ---

    override fun onResume() {
        super.onResume()
        if (::sensorManager.isInitialized) {
            sensorManager.start()
        }
    }

    override fun onPause() {
        super.onPause()
        if (::sensorManager.isInitialized) {
            sensorManager.stop()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraService.isInitialized) {
            cameraService.shutdown()
        }
        networkManager.disconnect()
    }

    // --- Permissions ---

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == Utils.PERMISSION_REQUEST_CODE) {
            if (grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
                initializeModules()
            } else {
                Toast.makeText(this, "Camera permission is required for Echoes", Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }
}
