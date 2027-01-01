package com.evan17g.screenlimiter.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import com.evan17g.screenlimiter.data.AppLimitRepository
import com.evan17g.screenlimiter.model.AppLimitConfig
import com.evan17g.screenlimiter.ui.delay.AppDelayActivity
import com.evan17g.screenlimiter.ui.delay.AppDelayActivityState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ScreenLimiterAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "ScreenLimiter"

        @Volatile
        var instance: ScreenLimiterAccessibilityService? = null
            private set
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var repository: AppLimitRepository

    @Volatile
    private var isLimiterActive = true

    @Volatile
    private var monitoredAppsMap = mapOf<String, AppLimitConfig>()

    private var grayscaleJob: Job? = null
    private var currentMonitoredPackage: String? = null
    private var activeSecondsInCurrentPhase = 0
    private var isCurrentlyInGrayscale = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        repository = AppLimitRepository(applicationContext)

        serviceScope.launch {
            combine(
                repository.isServiceEnabledFlow,
                repository.limitedAppsFlow
            ) { isEnabled, apps ->
                isEnabled to apps.filter { it.isEnabled }.associateBy { it.packageName }
            }.collect { (isEnabled, appsMap) ->
                isLimiterActive = isEnabled
                monitoredAppsMap = appsMap
                Log.d(TAG, "Monitored apps updated: ${appsMap.keys}")
            }
        }

        startGrayscaleMonitoring()
    }

    private fun startGrayscaleMonitoring() {
        grayscaleJob?.cancel()
        grayscaleJob = serviceScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000L)

                val foregroundPkg = AppUnlockManager.currentForegroundPackage
                val config = if (isLimiterActive) monitoredAppsMap[foregroundPkg] else null
                val isActiveForGrayscale = foregroundPkg != null && config != null &&
                        (config.startDelaySeconds <= 0 || AppUnlockManager.isAppUnlocked(foregroundPkg))
                val activeConfig = if (isActiveForGrayscale) config else null

                if (activeConfig != null && activeConfig.isEnabled && activeConfig.grayscaleIntervalMinutes > 0 && activeConfig.grayscaleDurationMinutes > 0) {
                    if (currentMonitoredPackage != foregroundPkg) {
                        currentMonitoredPackage = foregroundPkg
                        activeSecondsInCurrentPhase = 0
                        isCurrentlyInGrayscale = false
                        GrayscaleManager.setGrayscale(applicationContext, false)
                    }

                    activeSecondsInCurrentPhase++

                    val intervalSec = activeConfig.grayscaleIntervalMinutes * 60
                    val durationSec = activeConfig.grayscaleDurationMinutes * 60

                    if (!isCurrentlyInGrayscale) {
                        if (activeSecondsInCurrentPhase >= intervalSec) {
                            isCurrentlyInGrayscale = true
                            activeSecondsInCurrentPhase = 0
                            GrayscaleManager.setGrayscale(applicationContext, true)
                            Log.d(TAG, "Intermittent grayscale TRIGGERED for ${activeConfig.appName} (${activeConfig.grayscaleDurationMinutes}m duration)")
                        }
                    } else {
                        if (activeSecondsInCurrentPhase >= durationSec) {
                            isCurrentlyInGrayscale = false
                            activeSecondsInCurrentPhase = 0
                            GrayscaleManager.setGrayscale(applicationContext, false)
                            Log.d(TAG, "Intermittent grayscale ENDED for ${activeConfig.appName}. Returning to normal color.")
                        }
                    }
                } else {
                    if (currentMonitoredPackage != null || isCurrentlyInGrayscale) {
                        currentMonitoredPackage = null
                        activeSecondsInCurrentPhase = 0
                        if (isCurrentlyInGrayscale) {
                            isCurrentlyInGrayscale = false
                            GrayscaleManager.setGrayscale(applicationContext, false)
                        }
                    }
                }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val packageName = event.packageName?.toString() ?: return
        val className = event.className?.toString() ?: ""
        val selfPackage = applicationContext.packageName

        if (isIgnoredPackage(packageName, selfPackage)) {
            Log.d(TAG, "Event IGNORED (system/keyboard/self): pkg='$packageName', class='$className'")
            return
        }

        Log.d(TAG, "Event RECEIVED: pkg='$packageName', class='$className', currentForeground='${AppUnlockManager.currentForegroundPackage}'")

        // Notify unlock manager of package change to manage session unlocks
        AppUnlockManager.onForegroundPackageChanged(packageName, selfPackage)

        if (!isLimiterActive) {
            Log.d(TAG, "Limiter is disabled globally. Skipping.")
            return
        }

        val config = monitoredAppsMap[packageName] ?: run {
            Log.d(TAG, "Package '$packageName' is not monitored.")
            return
        }

        if (config.startDelaySeconds <= 0) {
            return
        }

        if (AppDelayActivityState.isShowing) {
            Log.d(TAG, "AppDelayActivity is ALREADY showing. Bypassing re-launch for '$packageName'.")
            return
        }

        val isUnlocked = AppUnlockManager.isAppUnlocked(packageName)
        if (!isUnlocked) {
            Log.d(TAG, ">>> LAUNCHING OVERLAY for $packageName <<<")
            launchDelayOverlay(config)
        } else {
            Log.d(TAG, "Package '$packageName' is ALREADY UNLOCKED. Bypassing overlay.")
        }
    }

    private fun isIgnoredPackage(packageName: String, selfPackage: String): Boolean {
        if (packageName.isEmpty() || packageName == selfPackage) {
            return true
        }

        // Ignore System UI & Framework windows
        if (packageName == "android" || packageName == "com.android.systemui" || packageName.startsWith("com.android.systemui")) {
            return true
        }

        // Ignore soft keyboard / input method packages (e.g. Gboard, Samsung Keyboard)
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        return imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
    }

    private fun launchDelayOverlay(config: AppLimitConfig) {
        val intent = Intent(this, AppDelayActivity::class.java).apply {
            putExtra(AppDelayActivity.EXTRA_PACKAGE_NAME, config.packageName)
            putExtra(AppDelayActivity.EXTRA_APP_NAME, config.appName)
            putExtra(AppDelayActivity.EXTRA_DELAY_SECONDS, config.startDelaySeconds)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // Required method for AccessibilityService
    }

    override fun onDestroy() {
        super.onDestroy()
        grayscaleJob?.cancel()
        GrayscaleManager.setGrayscale(applicationContext, false)
        if (instance == this) {
            instance = null
        }
        serviceScope.cancel()
    }
}
