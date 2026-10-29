package com.evan17g.screenlimiter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.evan17g.screenlimiter.ui.ScreenLimiterMainScreen
import com.evan17g.screenlimiter.ui.theme.ScreenLimiterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScreenLimiterTheme {
                ScreenLimiterMainScreen()
            }
        }
    }
}
