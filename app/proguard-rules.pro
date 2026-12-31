# Keep AppLimitConfig data class intact for JSON serialization/deserialization
-keep class com.evan17g.screenlimiter.model.AppLimitConfig { *; }

# Keep Accessibility Service and Broadcast Receivers/Activities if accessed via reflection
-keep class com.evan17g.screenlimiter.service.ScreenLimiterAccessibilityService { *; }
-keep class com.evan17g.screenlimiter.ui.delay.AppDelayActivity { *; }
