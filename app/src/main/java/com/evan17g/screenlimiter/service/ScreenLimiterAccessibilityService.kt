package com.evan17g.screenlimiter.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.evan17g.screenlimiter.data.AppLimitRepository
import com.evan17g.screenlimiter.model.AppLimitConfig
import com.evan17g.screenlimiter.ui.delay.AppDelayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ScreenLimiterAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var repository: AppLimitRepository

    @Volatile
    private var isLimiterActive = true

    @Volatile
    private var monitoredAppsMap = mapOf<String, AppLimitConfig>()

    override fun onCreate() {
        super.onCreate()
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
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val packageName = event.packageName?.toString() ?: return
        val selfPackage = applicationContext.packageName

        if (packageName.isEmpty() || packageName == selfPackage) {
            return
        }

        // Notify unlock manager of package change to manage session unlocks
        AppUnlockManager.onForegroundPackageChanged(packageName, selfPackage)

        if (!isLimiterActive) {
            return
        }

        val config = monitoredAppsMap[packageName] ?: return
        if (config.startDelaySeconds <= 0) {
            return
        }

        if (!AppUnlockManager.isAppUnlocked(packageName)) {
            launchDelayOverlay(config)
        }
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
        serviceScope.cancel()
    }
}
