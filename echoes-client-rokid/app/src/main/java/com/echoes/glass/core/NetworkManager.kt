package com.echoes.glass.core

import android.graphics.Bitmap
import android.util.Log
import com.echoes.glass.utils.Utils
import com.google.gson.Gson
import com.google.gson.JsonObject
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * NetworkManager — The Voice Channel of Echoes
 *
 * OkHttp-based WebSocket client for real-time communication
 * with the Echoes AI backend.
 */
class NetworkManager {

    companion object {
        private const val TAG = "EchoesNetwork"
        private const val PING_INTERVAL_SEC = 30L
    }

    private val client = OkHttpClient.Builder()
        .readTimeout(30, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .pingInterval(PING_INTERVAL_SEC, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private val gson = Gson()

    // Connection state
    @Volatile
    var isConnected = false
        private set

    // Callbacks
    var onConnected: (() -> Unit)? = null
    var onDisconnected: ((reason: String) -> Unit)? = null
    var onResultReceived: ((text: String) -> Unit)? = null
    var onError: ((error: String) -> Unit)? = null

    /**
     * Connect to the Echoes server WebSocket.
     *
     * @param url WebSocket URL, e.g. "ws://192.168.1.100:8000/ws"
     */
    fun connect(url: String) {
        if (isConnected) {
            Log.w(TAG, "Already connected")
            return
        }

        Log.i(TAG, "🔌 Connecting to $url ...")
        val request = Request.Builder().url(url).build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                isConnected = true
                Log.i(TAG, "✅ Connected to server")
                onConnected?.invoke()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = gson.fromJson(text, JsonObject::class.java)
                    val type = json.get("type")?.asString ?: ""

                    when (type) {
                        "pong" -> Log.d(TAG, "🏓 Pong received")
                        "result" -> {
                            val resultText = json.get("text")?.asString ?: ""
                            Log.i(TAG, "📝 Result: ${resultText.take(80)}...")
                            onResultReceived?.invoke(resultText)
                        }
                        "error" -> {
                            val errorMsg = json.get("message")?.asString ?: "Unknown error"
                            Log.e(TAG, "❌ Server error: $errorMsg")
                            onError?.invoke(errorMsg)
                        }
                        else -> Log.w(TAG, "Unknown message type: $type")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to parse message: $text", e)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                isConnected = false
                Log.i(TAG, "🔌 Connection closing: $reason")
                webSocket.close(1000, null)
                onDisconnected?.invoke(reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                isConnected = false
                val msg = t.message ?: "Unknown failure"
                Log.e(TAG, "❌ Connection failed: $msg", t)
                onError?.invoke(msg)
                onDisconnected?.invoke(msg)
            }
        })
    }

    /**
     * Send a captured frame to the server for AI processing.
     *
     * @param bitmap The camera frame to send.
     */
    fun sendFrame(bitmap: Bitmap) {
        if (!isConnected || webSocket == null) {
            Log.w(TAG, "Cannot send frame — not connected")
            return
        }

        val base64 = Utils.bitmapToBase64(bitmap)
        val payload = gson.toJson(mapOf("type" to "frame", "data" to base64))

        val sent = webSocket?.send(payload) ?: false
        if (sent) {
            Log.i(TAG, "📤 Frame sent (${base64.length} chars)")
        } else {
            Log.e(TAG, "❌ Failed to send frame")
        }
    }

    /**
     * Send a ping to test server connectivity.
     */
    fun sendPing() {
        if (!isConnected || webSocket == null) return
        val payload = gson.toJson(mapOf("type" to "ping"))
        webSocket?.send(payload)
    }

    /**
     * Disconnect from the server.
     */
    fun disconnect() {
        webSocket?.close(1000, "Client closing")
        webSocket = null
        isConnected = false
        Log.i(TAG, "Disconnected from server")
    }
}
