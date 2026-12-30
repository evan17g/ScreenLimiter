# ScreenLimiter

ScreenLimiter is an app designed to limit screen time on targeted applications via passive friction mechanisms. This app relies on two primary features: delayed start and intermittent grayscale.
The delayed start feature interrupts target app opens, forcing users to wait for a short period of time on an overlay screen.
This feature aims to prevent mindless app opens by giving the user a chance to exit the app before they begin using it.
The intermittent grayscale feature aims to prevent mindless scrolling by reducing the salience of the application on a fixed interval schedule.
The goal with both of these mechanisms is that they give the user more opportunities to make conscious decisions about how they are using an app.

## Setup



`& "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe" shell pm grant com.evan17g.screenlimiter android.permission.WRITE_SECURE_SETTINGS`
