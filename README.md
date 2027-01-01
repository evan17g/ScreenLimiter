# ScreenLimiter

ScreenLimiter is an app designed to limit screen time on targeted applications via passive friction mechanisms. This app relies on two primary features: delayed start and intermittent grayscale.
The delayed start feature interrupts target app opens, forcing users to wait for a short period of time on an overlay screen.
This feature aims to prevent mindless app opens by giving the user a chance to exit the app before they begin using it.
The intermittent grayscale feature aims to prevent mindless scrolling by reducing the salience of the application on a fixed interval schedule.
The goal with both of these mechanisms is that they give the user more opportunities to make conscious decisions about how they are using an app.

## Setup

### Download APK

The first step to access the ScreenLimiter application is to download the Android Package Kit (APK) associated with the latest release. Navigate 
[here](https://github.com/evan17g/ScreenLimiter/releases/latest) on your Android device to download the .apk file. Open the APK to begin the installation process.

### Enable Color Correction Permissions

The next step is to manually enable color correction permissions via `android.permission.WRITE_SECURE_SETTINGS` which is necessary to securely implement grayscale coloring without using overlay screens.
The problem with this implementation is that it is designed to only be used by system applications, so you will need to manually grant the permission via USB Debugging.
You can also choose to skip this step, but the grayscale feature will not work, so this is not recommended.

To enable the permission complete the following steps:

1. From your mobile device, enable USB Debugging via `Settings -> Developer Options -> USB Debugging`. If necessary, you can enable developer options by navigating to `Settings -> Software Information` and tapping seven times on the Build number.

2. Connect your device to a computer via USB cable.

3. From your computer, check if you have the Android Debug Bridge installed (adb):

    ```shell
       adb version
    ```

    If it is not installed, you should acquire it before continuing. The Windows command to do so is as follows:

    ```shell
       winget install -e --id Google.PlatformTools
    ```

5. Open a terminal session and enter the following command to view connected devices. Assuming USB debugging is active, your phone should be listed.

    ```powershell
      adb devices
    ```

6. Now enter this command, replacing **\<serial\>** with the device serial number returned by the previous command.

    ```powershell
      adb -s <serial> shell pm grant com.evan17g.screenlimiter android.permission.WRITE_SECURE_SETTINGS
    ```

### Enable Accessibility Permissions

The final step to setup the application is to grant accessibility permissions. To do this, start by opening the ScreenLimiter app on your phone.
There will be a red banner informing you that permissions are required, and a button to take you to the necessary settings.
After clicking this button, navigate to **Installed Services** and click on *ScreenLimiter*. You should not enable the shortcut; toggle the app itself.

## Update Instructions

If you already have the app installed and configured on your mobile device, you can update to a new version without losing your cached data or granted permissions.
Simply navigate to the [latest release page](https://github.com/evan17g/ScreenLimiter/releases/latest) and download the newest APK file on your phone. Once you open the apk it will give you the option to apply the update.
