# TV Lock
[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/M8K423K344)

A simple PIN lock for apps on Android TV / Google TV. Pick apps (like YouTube) from a list, and they ask for a PIN every time they are opened.

## Screenshots

The list of apps. Locked apps show **Needs PIN**:

<img src="docs/screenshots/app-list.png" alt="App list with YouTube locked" width="720">

Settings: change the PIN, check for updates, and switch the app lock on or off:

<img src="docs/screenshots/settings.png" alt="Settings panel" width="720">

What you see when someone opens a locked app:

<img src="docs/screenshots/pin-screen.png" alt="PIN screen shown over a locked app" width="720">

## Download

1. Open the [latest release](https://github.com/Stradios/TVLock/releases/latest).
2. Under **Assets**, download **TV.Lock.apk**.
3. Install it on your TV (see below).

## Build the APK yourself (optional)

1. Install Android Studio (free) on a computer.
2. Choose **File > Open** and select this `TVLock` folder. Let Gradle sync finish (it downloads what it needs and creates the Gradle wrapper).
3. Choose **Build > Generate Signed App Bundle / APK > APK**, or run `gradle assembleRelease`.
4. When it finishes, click **locate**. The file is `app/build/outputs/apk/release/app-release.apk`.

## Install on the TV

Easiest (copy `TV.Lock.apk` to the TV): the "Send Files to TV" app (on both the TV and your phone) or a USB stick with a file manager app on the TV. Or with ADB:

```
adb connect <TV-IP-address>
adb install TV.Lock.apk
```

(Turn on Developer options on the TV: Settings > Device Preferences > About > press Build several times. Then enable USB/network debugging. Allow "Install unknown apps" for your file manager if you use one.)

## First-time setup on the TV

1. Open **TV Lock**. Create a PIN of 4 to 6 digits, then enter it again to confirm.
2. In the list screen, press the button **Turn on the app lock service** and switch **TV Lock** on in the Accessibility list.
3. Press **Allow TV Lock to appear on top of apps** and allow it (if the TV asks).
4. Go through the list with the D-pad and press OK on every app that should need a PIN, for example YouTube. The switch turns on and the row says "Needs PIN".

The status box at the top turns green when everything is switched on.

On Android 13 and newer, if **App lock service** switches on and then jumps back to off, see [If the app lock service switches itself off](#if-the-app-lock-service-switches-itself-off-android-13-and-newer) below. It needs one command, once.

## Change the PIN

In **Settings** press **Change PIN**. Enter your current PIN, then the new PIN twice. Your locked apps are kept.

## Updates

TV Lock looks at the latest release on GitHub when you open the app list. If there is a newer version it asks **Update now?** (or **Not now**, which stops it asking again for that version).

- **Check for updates** (in Settings) checks right away.
- **Auto-check for updates: ON/OFF** turns the automatic check off. Nothing is then sent over the internet.
- The first time, Android asks you to allow TV Lock to install apps.
- Updates only install over the previous version if both were signed with the same key. The GitHub build uses the key stored in the repository secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD`. Keep a backup of that key.

## Support

Press **Support on Ko-fi** in the app list to see a QR code and the link: https://ko-fi.com/stradiostv

## Settings

Press **Settings** at the top of the app list. The panel has:

- **Change PIN**
- **Check for updates**
- **Auto-check for updates: ON/OFF**
- **App lock service: ON/OFF**: the service that notices when a locked app opens. Turning it off pauses all locking, so it asks you to confirm first.
- **Appear on top of apps: ON/OFF**: lets the PIN screen show on top of a locked app.

Press Back to close the panel. The version you have installed is shown at the top, next to **Support on Ko-fi**.

For the two ON/OFF buttons, Android decides how they work:

- **Without the one-time step below**, TV Lock opens the matching system screen and you flip the switch there.
- **With the one-time step below**, the app lock service is switched on or off right inside TV Lock.

## Keep protection on after updates (one-time ADB step)

Android can switch the app lock service off when an app is updated, and an app cannot switch its own accessibility service back on unless you allow it once. Run this one time from your computer (TV connected with ADB):

```
adb shell pm grant com.tvlock.app android.permission.WRITE_SECURE_SETTINGS
adb shell pm grant com.tvlock.app android.permission.SYSTEM_ALERT_WINDOW
```

After that, when you update from inside TV Lock, the service is switched back on by itself. If the second command is refused on your TV, skip it and use the **Appear on top of apps** button instead.

Without this step everything still works, but after an update you may have to press **App lock service** (and **Appear on top of apps**) in Settings once to switch them on again.

## If the app lock service switches itself off (Android 13 and newer)

Android blocks apps that were installed from a downloaded file (a browser or file manager) from using accessibility services. The symptom: you switch **App lock service** on and it jumps back to off a second later.

Who is affected:

- **Installed with ADB (`adb install`)**: normally nothing to do.
- **Installed by opening the APK on the TV** (file manager, browser): Android may block it.
- **Updating from version 1.4 or older**: those versions installed updates in a way that brought the block back. From 1.5, updates inside TV Lock are installed the way app stores do it, and the setting stays as it is.

The fix is one command, **run once**, from a computer with the TV connected over ADB. Then switch the service on again:

```
adb shell appops set com.tvlock.app ACCESS_RESTRICTED_SETTINGS allow
```

If more than one device is connected, add `-s <TV-IP-address>:<port>` after `adb`. To see the current state, replace `set` with `get` and remove `allow`: `allow` is good, `deny` means it is still blocked.

After that, updates from inside TV Lock (version 1.5 and newer) keep working without repeating this.

## Keep protection on after updates (one-time ADB step)

Android can switch the app lock service off when an app is updated, and an app cannot switch its own accessibility service back on unless you allow it once. Run this one time from your computer (TV connected with ADB):

```
adb shell pm grant com.tvlock.app android.permission.WRITE_SECURE_SETTINGS
adb shell pm grant com.tvlock.app android.permission.SYSTEM_ALERT_WINDOW
```

After that, when you update from inside TV Lock, the service is switched back on by itself. If the second command is refused on your TV, skip it and use the **Appear on top of apps** button instead.

Without this step everything still works, but after an update you may have to press **App lock service** (and **Appear on top of apps**) in Settings once to switch them on again.

## If the app lock service switches itself off (Android 13 and newer)

Android blocks apps that were installed from a downloaded file from using accessibility services. The symptom: you switch **App lock service** on and it jumps back to off a second later. Updates inside TV Lock are installed the way app stores do it to avoid this (from version 1.5).

If it still happens, for example after updating from an older version, run this once from your computer (TV connected with ADB), then switch the service on again:

```
adb shell appops set com.tvlock.app ACCESS_RESTRICTED_SETTINGS allow
```

If more than one device is connected, add `-s <TV-IP-address>:<port>` after `adb`.

## How it behaves

- Opening TV Lock always asks for the PIN first.
- Opening a locked app shows the PIN screen on top of it. Correct PIN opens the app. "Back to home" or the Back button goes to the home screen.
- Leaving the app and opening it again asks for the PIN again. So does standby.
- 5 wrong PINs in a row pauses entry (30 s, then longer).
- The PIN is stored as a salted hash, not as plain text.
- There is no PIN recovery. If you forget it, Settings is locked too, so remove TV Lock from a computer with ADB: `adb uninstall com.tvlock.app`.
- **Settings, App info (Force stop) and uninstall always ask for the PIN** (from version 1.1). A child cannot force-stop TV Lock or turn off its service without the code. These screens are not shown in the app list because they cannot be turned off.

## Limits

This is a simple lock, not unbreakable security:

- Settings, App info and uninstall are protected, but other ways to remove an app are not. For example, a store app such as Google Play can uninstall apps, so lock it in the list too. Anyone with ADB access to the TV can also uninstall TV Lock.
- Some TV brands add their own restrictions on accessibility services or overlays. Standard Android TV and Google TV are the target.
- Casting to the TV (e.g. from a phone) is not blocked.

## Project layout

- `PinStore.kt` PIN hash, locked-app list, wrong-attempt pause
- `PinPad.kt` the on-screen number pad (also accepts number keys on the remote)
- `MainActivity.kt` create PIN / enter PIN
- `AppListActivity.kt` app list and status
- `AppLockService.kt` detects when a locked app opens
- `LockActivity.kt` the PIN screen shown over a locked app
