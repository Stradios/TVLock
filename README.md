# TV Lock
[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/M8K423K344)

A simple PIN lock for apps on Android TV and Google TV.

Pick apps like YouTube from a list. Every time someone opens one of them, TV Lock asks for your PIN first. Handy for keeping kids out of apps you don't want them in.

- Choose which apps need a PIN, with the TV remote
- The PIN is asked every time, not just once
- Settings, App info (Force stop) and uninstall are always protected, so TV Lock can't be switched off without the PIN
- Change your PIN, check for updates and switch the lock on or off inside the app
- Free, and no account needed

## Screenshots

The list of apps. Locked apps show **Needs PIN**:

<img src="docs/screenshots/app-list.png" alt="App list with YouTube locked" width="720">

Settings: change the PIN, check for updates, and switch the app lock on or off:

<img src="docs/screenshots/settings.png" alt="Settings panel" width="720">

What you see when someone opens a locked app:

<img src="docs/screenshots/pin-screen.png" alt="PIN screen shown over a locked app" width="720">

## Quick start

### 1. Download

Open the [latest release](https://github.com/Stradios/TVLock/releases/latest) and download **TV.Lock.apk** from **Assets**.

### 2. Put it on your TV

The easiest way is the free **Send Files to TV** app (install it on both your phone and your TV), or copy the file to a USB stick and open it with a file manager app on the TV. Android will ask you to allow installing from that app.

Comfortable with a computer? You can also install with ADB (see **Advanced** at the bottom of this page).

### 3. Set it up

1. Open **TV Lock**. Create a PIN of 4 to 6 digits and enter it again to confirm.
2. The box at the top is orange until two permissions are on. Press **Settings** at the top right.
3. Press **App lock service: OFF**. Android's Accessibility list opens. Switch **TV Lock** on, then go back.
4. Press **Appear on top of apps: OFF**, allow it, and go back.
5. Press **Back** to leave Settings. The box at the top turns green.
6. Press OK on each app you want to lock, for example YouTube. The row changes to **Needs PIN**.

That's it. Try opening a locked app: the PIN screen should appear.

> **The service switches back off by itself?** That is an Android 13+ safety feature. See [Troubleshooting](#troubleshooting).

## Good to know

- Opening TV Lock itself always asks for the PIN.
- Opening a locked app asks for the PIN every time, and again after the TV has been in standby.
- Five wrong PINs in a row pause entry for 30 seconds, then longer.
- **Lock Play Store too.** Store apps can uninstall apps, so add it to your locked list.
- There is no PIN recovery. If you forget it, see [Troubleshooting](#troubleshooting).
- This is a simple lock, not unbreakable security. Casting to the TV from a phone is not blocked, and anyone who can connect to the TV with ADB can remove TV Lock.

## Using TV Lock

Press **Settings** at the top of the app list. Press Back to close it.

| Button | What it does |
| --- | --- |
| Change PIN | Enter your current PIN, then a new one twice. Your locked apps are kept. |
| Check for updates | Looks for a newer version right away |
| Auto-check for updates: ON/OFF | Checks for updates when you open the app list. When OFF, nothing is sent over the internet. |
| App lock service: ON/OFF | The part that notices when a locked app opens. Turning it off pauses all locking, so it asks you to confirm. |
| Appear on top of apps: ON/OFF | Lets the PIN screen show on top of a locked app |

The version you have installed is shown at the top, next to **Support on Ko-fi**.

### Updating

When a new version is out, TV Lock asks **Update now?**. Press OK to download and install it. The first time, Android asks you to allow TV Lock to install apps. Your PIN and locked apps are kept.

Choose **Not now** and TV Lock stops asking about that version (**Check for updates** still offers it).

## Troubleshooting

**I switch on "App lock service" and it jumps back to off.**
Android 13 and newer blocks apps that were installed from a downloaded file from using accessibility. It needs one command, once, from a computer. See **Fix: the service switches itself off** in Advanced below.

**A locked app opens without asking for the PIN.**
Check that the box at the top of the app list is green. If it is orange, open **Settings** and switch on whatever is OFF. Also make sure the app shows **Needs PIN** in the list.

**I forgot my PIN.**
There is no recovery, because Settings is locked too. From a computer, remove the app with ADB (`adb uninstall com.tvlock.app`), install it again and create a new PIN. See **Install with ADB** in Advanced below.

**After an update the lock is off.**
Open **Settings** and switch on **App lock service** again. To avoid this, see **Keep the lock on after updates** in Advanced below.

## Support the project

TV Lock is free. If you like it, press **Support on Ko-fi** in the app, or visit https://ko-fi.com/stradiostv

## License

TV Lock is open source under the [MIT License](LICENSE). Copyright (c) 2026 Stradios. You may use, copy, modify and share it, as long as the copyright notice stays. It comes with no warranty.

---

## Advanced

The sections below are for people comfortable with a computer and a terminal. You don't need any of this to use TV Lock. Click a heading to open it.

<details>
<summary><b>Install with ADB</b></summary>

1. On the TV, turn on Developer options: **Settings > Device Preferences > About**, then press **Build** several times.
2. In Developer options, turn on **USB debugging** or **Wireless debugging**.
3. From your computer:

```
adb connect <TV-IP-address>:<port>
adb install TV.Lock.apk
```

Use `adb install -r TV.Lock.apk` to install over an older version and keep the PIN and locked apps.

If more than one device is connected, add `-s <TV-IP-address>:<port>` right after `adb`, for example `adb -s 192.168.68.110:36207 shell ...`. The address and port can change each time wireless debugging restarts.

To remove the app (for example after forgetting the PIN): `adb uninstall com.tvlock.app`
</details>

<details>
<summary><b>Fix: the service switches itself off (Android 13 and newer)</b></summary>

Android blocks apps that were installed from a downloaded file (a browser or file manager) from using accessibility services. The symptom: you switch **App lock service** on and it jumps back to off a second later.

Who is affected:

- **Installed with ADB**: normally nothing to do.
- **Installed by opening the APK on the TV** (file manager, browser): Android may block it.
- **Updating from version 1.4 or older**: those versions installed updates in a way that brought the block back. From 1.5, updates inside TV Lock are installed the way app stores do it, and the setting stays as it is.

The fix is one command, **run once**. Then switch the service on again:

```
adb shell appops set com.tvlock.app ACCESS_RESTRICTED_SETTINGS allow
```

To see the current state, use `get` instead of `set ... allow`:

```
adb shell appops get com.tvlock.app ACCESS_RESTRICTED_SETTINGS
```

`allow` is good. `deny` means it is still blocked.
</details>

<details>
<summary><b>Keep the lock on after updates (optional)</b></summary>

Android can switch the app lock service off when an app is updated, and an app can't switch its own accessibility service back on unless you allow it once. Run this one time from your computer:

```
adb shell pm grant com.tvlock.app android.permission.WRITE_SECURE_SETTINGS
adb shell pm grant com.tvlock.app android.permission.SYSTEM_ALERT_WINDOW
```

After that:

- The **App lock service** button in Settings switches the service on and off right inside TV Lock, instead of opening Android's Accessibility list.
- When you update from inside TV Lock, the service is switched back on by itself.

If the second command is refused on your TV, skip it and use the **Appear on top of apps** button in Settings instead.

Without this step everything still works. After an update you may just have to press **App lock service** in Settings once.
</details>

<details>
<summary><b>How updates work</b></summary>

- TV Lock asks the GitHub API for the latest release of `Stradios/TVLock` and compares its tag (for example `V1.8`) with the installed version.
- If it is newer, it downloads `TV.Lock.apk` from that release, checks that the file is an APK of this app, and installs it with a PackageInstaller session. Android shows its own confirmation screen.
- Android only installs an update over an existing app if both were signed with the **same key**. See the next section.
- With **Auto-check for updates** set to OFF, the app makes no network requests unless you press **Check for updates**.
</details>

<details>
<summary><b>Build it yourself and publish releases</b></summary>

**Build in Android Studio**

1. Install Android Studio (free) and choose **File > Open** on this folder. Let Gradle sync finish.
2. Choose **Build > Generate Signed App Bundle / APK > APK**, or run `gradle assembleRelease`.
3. The file is `app/build/outputs/apk/release/app-release.apk`.

A build made on your own computer without the project's signing key is signed with the standard debug key, so it **can't be installed over** a release from GitHub (and the other way round). Uninstall first if you switch.

**Releases (GitHub Actions)**

The workflow in `.github/workflows/build-apk.yml` builds the app on every push to `main`. When you publish a release with a tag like `V1.8`, it attaches the signed `TV.Lock.apk` to that release.

Signing needs two repository secrets (**Settings > Secrets and variables > Actions**):

- `KEYSTORE_BASE64`: your keystore file as one line of base64 (`base64 -w0 tvlock.jks`)
- `KEYSTORE_PASSWORD`: its password (the key alias is `tvlock` and uses the same password)

Create the keystore once with:

```
keytool -genkeypair -keystore tvlock.jks -alias tvlock -keyalg RSA -keysize 2048 -validity 10000
```

**Back up `tvlock.jks` and the password.** If you lose either, nobody can install a new version over the old one. Never commit the keystore to the repository.

To change the version number, edit `versionCode` and `versionName` in `app/build.gradle.kts`.
</details>

<details>
<summary><b>Project layout</b></summary>

| File | What it does |
| --- | --- |
| `MainActivity.kt` | Create the PIN (first run) or enter it |
| `AppListActivity.kt` | App list, Settings panel, updates |
| `ChangePinActivity.kt` | Change the PIN |
| `LockActivity.kt` | The PIN screen shown over a locked app |
| `AppLockService.kt` | Accessibility service that notices when a locked app opens |
| `SystemGuard.kt` | Finds the Settings, App info and uninstall screens that are always protected |
| `PinStore.kt` | PIN hash, locked-app list, wrong-attempt pause, settings |
| `PinPad.kt` | The on-screen number pad (also accepts number keys on the remote) |
| `AppAdapter.kt` | The rows in the app list |
| `AccessibilityToggle.kt` | Switches the service on and off (needs the optional ADB permission) |
| `UpdateChecker.kt` | Looks for a new release on GitHub and downloads it |
| `InstallResultReceiver.kt` | Receives the result of an update install |
| `UpdateRestoreReceiver.kt` | Switches the service back on after an update (needs the optional ADB permission) |
| `Support.kt` | The Ko-fi support pop-up with the QR code |
</details>

Tested on a Philips Android TV (Android 14) and on Waydroid. Standard Android TV and Google TV are the target, and some TV brands add their own restrictions on accessibility services and overlays.
