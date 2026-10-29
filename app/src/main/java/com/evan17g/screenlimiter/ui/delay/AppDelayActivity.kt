package com.evan17g.screenlimiter.ui.delay

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.evan17g.screenlimiter.service.AppUnlockManager
import com.evan17g.screenlimiter.ui.theme.ScreenLimiterTheme

class AppDelayActivity : ComponentActivity() {

    companion object {
        const val EXTRA_PACKAGE_NAME = "EXTRA_PACKAGE_NAME"
        const val EXTRA_APP_NAME = "EXTRA_APP_NAME"
        const val EXTRA_DELAY_SECONDS = "EXTRA_DELAY_SECONDS"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        disableWindowAnimation()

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
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finishAndRemoveTask()
        disableWindowAnimation()
    }

    private fun unlockAndProceed(packageName: String) {
        if (packageName.isNotEmpty()) {
            AppUnlockManager.unlockApp(packageName)
        }
        finishAndRemoveTask()
        disableWindowAnimation()
    }
}
