package com.evan17g.screenlimiter.ui.delay

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.evan17g.screenlimiter.service.AppUnlockManager
import com.evan17g.screenlimiter.service.ScreenLimiterAccessibilityService
import com.evan17g.screenlimiter.ui.theme.ScreenLimiterTheme

object AppDelayActivityState {
    @Volatile
    var isShowing: Boolean = false
}

class AppDelayActivity : ComponentActivity() {

    companion object {
        private const val TAG = "ScreenLimiter"
        const val EXTRA_PACKAGE_NAME = "EXTRA_PACKAGE_NAME"
        const val EXTRA_APP_NAME = "EXTRA_APP_NAME"
        const val EXTRA_DELAY_SECONDS = "EXTRA_DELAY_SECONDS"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        disableWindowAnimation()
        AppDelayActivityState.isShowing = true

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "App"
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 15)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                goHome()
            }
        })

        setContent {
            ScreenLimiterTheme {
                TakeABreathScreen(
                    appName = appName,
                    packageName = packageName,
                    delaySeconds = delaySeconds,
                    onGoHome = { goHome() },
                    onContinue = { unlockAndProceed(packageName) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppDelayActivityState.isShowing = true
    }

    override fun onPause() {
        super.onPause()
        AppDelayActivityState.isShowing = false
    }

    override fun onDestroy() {
        super.onDestroy()
        AppDelayActivityState.isShowing = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        Log.d(TAG, "AppDelayActivity onNewIntent received while showing. Bypassing timer reset.")
    }

    private fun disableWindowAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun goHome() {
        AppDelayActivityState.isShowing = false

        val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: ""
        if (packageName.isNotEmpty()) {
            try {
                val activityManager = getSystemService(ACTIVITY_SERVICE) as? ActivityManager
                activityManager?.killBackgroundProcesses(packageName)
                Log.d(TAG, "Killed background process for target app: '$packageName'")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to kill process for '$packageName'", e)
            }
        }

        val service = ScreenLimiterAccessibilityService.instance
        if (service != null) {
            // First send BACK action to dismiss/exit the target app that was launching in the background
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            // Then send HOME action to return smoothly to launcher
            service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
        } else {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(homeIntent)
        }

        // Calling finishAndRemoveTask() removes the entire task stack (including the blocked app) from Recents!
        finishAndRemoveTask()
        disableWindowAnimation()
    }

    private fun unlockAndProceed(packageName: String) {
        AppDelayActivityState.isShowing = false
        if (packageName.isNotEmpty()) {
            AppUnlockManager.unlockApp(packageName)
        }
        // Calling finish() leaves the unlocked app active in its task stack
        finish()
        disableWindowAnimation()
    }
}
