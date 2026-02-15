package com.echoes.glass.utils

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Base64
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream

/**
 * Utility functions for the Echoes client.
 */
object Utils {

    const val PERMISSION_REQUEST_CODE = 1001

    /**
     * Required permissions for Echoes.
     */
    val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA,
    )

    /**
     * Check if all required permissions are granted.
     */
    fun hasAllPermissions(activity: Activity): Boolean {
        return REQUIRED_PERMISSIONS.all {
            ContextCompat.checkSelfPermission(activity, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Request missing permissions.
     */
    fun requestPermissions(activity: Activity) {
        ActivityCompat.requestPermissions(
            activity,
            REQUIRED_PERMISSIONS,
            PERMISSION_REQUEST_CODE
        )
    }

    /**
     * Convert a Bitmap to a Base64-encoded JPEG string.
     *
     * @param bitmap Source bitmap.
     * @param quality JPEG compression quality (0-100).
     * @return Base64-encoded string.
     */
    fun bitmapToBase64(bitmap: Bitmap, quality: Int = 70): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
