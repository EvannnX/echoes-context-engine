package com.echoes.glass.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.YuvImage
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * CameraService — The Eyes of Echoes (Client Side)
 *
 * Manages CameraX lifecycle and provides frame capture capability.
 * Designed for Rokid Glass 3's front-facing camera.
 */
class CameraService(
    private val lifecycleOwner: LifecycleOwner
) {
    companion object {
        private const val TAG = "EchoesCameraService"
        private const val CAPTURE_WIDTH = 1280
        private const val CAPTURE_HEIGHT = 720
    }

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    // Latest captured frame (thread-safe access via synchronization)
    @Volatile
    private var latestFrame: Bitmap? = null

    /**
     * Start camera preview and image capture pipeline.
     *
     * @param previewView The PreviewView to bind the camera preview to.
     * @param onReady Callback when camera is ready.
     */
    fun startCamera(previewView: PreviewView, onReady: (() -> Unit)? = null) {
        val context = previewView.context
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()

                // Preview use case
                preview = Preview.Builder()
                    .setTargetResolution(android.util.Size(CAPTURE_WIDTH, CAPTURE_HEIGHT))
                    .build()
                    .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                // Image capture use case
                imageCapture = ImageCapture.Builder()
                    .setTargetResolution(android.util.Size(CAPTURE_WIDTH, CAPTURE_HEIGHT))
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()

                // Select back camera (front-facing on glasses)
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                // Unbind all and rebind
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )

                Log.i(TAG, "✅ Camera started successfully")
                onReady?.invoke()

            } catch (e: Exception) {
                Log.e(TAG, "❌ Camera start failed: ${e.message}", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    /**
     * Capture a single frame as a Bitmap.
     *
     * @param callback Called with the captured Bitmap, or null on failure.
     */
    fun captureFrame(callback: (Bitmap?) -> Unit) {
        val capture = imageCapture ?: run {
            Log.w(TAG, "ImageCapture not initialised")
            callback(null)
            return
        }

        capture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                @OptIn(ExperimentalGetImage::class)
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    val bitmap = imageProxyToBitmap(imageProxy)
                    latestFrame = bitmap
                    imageProxy.close()
                    callback(bitmap)
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Capture failed: ${exception.message}", exception)
                    callback(null)
                }
            }
        )
    }

    /**
     * Convert ImageProxy to Bitmap.
     */
    @OptIn(ExperimentalGetImage::class)
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap? {
        val image = imageProxy.image ?: return null
        val yBuffer = image.planes[0].buffer
        val uBuffer = image.planes[1].buffer
        val vBuffer = image.planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)
        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(android.graphics.Rect(0, 0, image.width, image.height), 80, out)

        val jpegBytes = out.toByteArray()
        return BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
    }

    /**
     * Release camera resources.
     */
    fun shutdown() {
        cameraProvider?.unbindAll()
        cameraExecutor.shutdown()
        Log.i(TAG, "Camera service shut down")
    }
}
