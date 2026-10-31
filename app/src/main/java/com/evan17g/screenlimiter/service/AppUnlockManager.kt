package com.evan17g.screenlimiter.service

import android.util.Log

/**
 * Manages in-memory unlock state for applications whose launch delay timer has completed.
 * An app remains unlocked ONLY while the user stays actively within that application.
 * The moment the user switches to a different app or home launcher, the unlock is immediately revoked.
 */
object AppUnlockManager {

    private const val TAG = "ScreenLimiter"

    @Volatile
    var currentForegroundPackage: String? = null
        private set

    @Volatile
    private var unlockedPackage: String? = null

    /**
     * Called whenever the system foreground window package changes.
     * Ignore ScreenLimiter's own overlay activity packages.
     */
    fun onForegroundPackageChanged(newPackageName: String, selfPackageName: String) {
        if (newPackageName.isEmpty() || newPackageName == selfPackageName) {
            return
        }

        val previous = currentForegroundPackage
        if (previous != newPackageName) {
            currentForegroundPackage = newPackageName
            Log.d(TAG, "Foreground package changed: '$previous' -> '$newPackageName'")

            // If the user navigated away from the unlocked app to a different app or launcher,
            // immediately revoke the unlock status.
            if (unlockedPackage != null && unlockedPackage != newPackageName) {
                Log.d(TAG, "Revoking unlock token for '$unlockedPackage' (user switched to '$newPackageName')")
                unlockedPackage = null
            }
        }
    }

    /**
     * Marks an app as unlocked for the current active foreground session.
     */
    fun unlockApp(packageName: String) {
        if (packageName.isNotEmpty()) {
            Log.d(TAG, "Unlocking app token for: '$packageName'")
            unlockedPackage = packageName
            currentForegroundPackage = packageName
        }
    }

    /**
     * Checks if the app is currently unlocked for this active session.
     */
    fun isAppUnlocked(packageName: String): Boolean {
        if (packageName.isEmpty()) return false
        val unlocked = unlockedPackage == packageName
        Log.d(TAG, "Checking unlock status for '$packageName': $unlocked (unlockedPackage='$unlockedPackage')")
        return unlocked
    }

    /**
     * Explicitly revokes unlock status for a package.
     */
    fun lockApp(packageName: String) {
        if (unlockedPackage == packageName) {
            Log.d(TAG, "Explicitly revoking unlock for '$packageName'")
            unlockedPackage = null
        }
    }

    /**
     * Clears all unlock tokens.
     */
    fun resetAll() {
        Log.d(TAG, "Resetting all unlock tokens")
        unlockedPackage = null
        currentForegroundPackage = null
    }
}
