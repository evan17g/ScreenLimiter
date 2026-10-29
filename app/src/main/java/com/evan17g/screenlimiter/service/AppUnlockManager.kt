package com.evan17g.screenlimiter.service

import java.util.concurrent.ConcurrentHashMap

/**
 * Manages in-memory unlock tokens for applications whose launch delay timer has completed.
 * Prevents re-triggering the delay overlay while the user remains actively within the same app session.
 */
object AppUnlockManager {

    private const val SESSION_TIMEOUT_MS = 15 * 60 * 1000L // 15 minutes session duration

    private val unlockedApps = ConcurrentHashMap<String, Long>()

    var currentForegroundPackage: String? = null
        private set

    /**
     * Called when the foreground app changes. Updates current foreground package and
     * ignores ScreenLimiter's own overlay activity packages.
     */
    fun onForegroundPackageChanged(newPackageName: String, selfPackageName: String) {
        // Ignore ScreenLimiter's own overlay / main activity launches
        if (newPackageName.isEmpty() || newPackageName == selfPackageName) {
            return
        }

        val previous = currentForegroundPackage
        currentForegroundPackage = newPackageName

        // If the user navigated away to a completely different third-party app,
        // revoke the previous app's unlock token so returning to it will re-trigger the delay.
        if (previous != null && previous != newPackageName) {
            unlockedApps.remove(previous)
        }
    }

    /**
     * Marks an app as temporarily unlocked for the current session.
     */
    fun unlockApp(packageName: String) {
        if (packageName.isNotEmpty()) {
            unlockedApps[packageName] = System.currentTimeMillis()
        }
    }

    /**
     * Checks if the app is currently unlocked for this session.
     */
    fun isAppUnlocked(packageName: String): Boolean {
        if (packageName.isEmpty()) return false
        val unlockTime = unlockedApps[packageName] ?: return false

        val isExpired = (System.currentTimeMillis() - unlockTime) > SESSION_TIMEOUT_MS
        if (isExpired) {
            unlockedApps.remove(packageName)
            return false
        }
        return true
    }

    /**
     * Explicitly revokes unlock status for a package.
     */
    fun lockApp(packageName: String) {
        unlockedApps.remove(packageName)
    }

    /**
     * Clears all unlock tokens.
     */
    fun resetAll() {
        unlockedApps.clear()
        currentForegroundPackage = null
    }
}
