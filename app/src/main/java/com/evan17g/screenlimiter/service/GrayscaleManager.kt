package com.evan17g.screenlimiter.service

import android.content.Context
import android.provider.Settings
import android.util.Log

/**
 * Manages turning device grayscale mode (monochrome) on and off via system settings
 * (same as Digital Wellbeing Bedtime Mode).
 */
object GrayscaleManager {
    private const val TAG = "ScreenLimiter"

    @Volatile
    private var isGrayscaleOn = false

    fun setGrayscale(context: Context, enabled: Boolean) {
        if (isGrayscaleOn == enabled) return
        isGrayscaleOn = enabled
        Log.d(TAG, "Setting intermittent grayscale mode: $enabled")

        try {
            val cr = context.contentResolver
            if (enabled) {
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", 1)
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer", 0) // 0 = Monochromacy / Grayscale
                Log.d(TAG, "System grayscale (Daltonizer) ENABLED successfully.")
            } else {
                Settings.Secure.putInt(cr, "accessibility_display_daltonizer_enabled", 0)
                Log.d(TAG, "System grayscale (Daltonizer) DISABLED successfully.")
            }
        } catch (e: Exception) {
            Log.w(
                TAG,
                "Could not modify system secure settings for grayscale. " +
                        "Note: WRITE_SECURE_SETTINGS permission is required (grant via adb shell pm grant com.evan17g.screenlimiter android.permission.WRITE_SECURE_SETTINGS): ${e.message}"
            )
        }
    }
}
