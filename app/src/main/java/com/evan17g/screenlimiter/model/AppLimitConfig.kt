package com.evan17g.screenlimiter.model

/**
 * Configuration model for screen limiting applied to a specific application.
 *
 * @param packageName Unique Android package identifier (e.g. com.instagram.android)
 * @param appName Human readable application label
 * @param isEnabled Whether limiting features are active for this app
 * @param startDelaySeconds Delay in seconds before launching the app
 * @param grayscaleIntervalMinutes Time interval in minutes between grayscale triggers
 * @param grayscaleDurationMinutes Duration in minutes that the screen stays grayscale
 */
data class AppLimitConfig(
    val packageName: String,
    val appName: String,
    val isEnabled: Boolean = true,
    val startDelaySeconds: Int = 15,
    val grayscaleIntervalMinutes: Int = 5,
    val grayscaleDurationMinutes: Int = 2
)
