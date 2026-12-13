package com.tvlock.app

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import kotlin.concurrent.thread

/**
 * The settings screen: pick which apps need a PIN, change the PIN, check for updates and
 * see that protection is switched on.
 * It can only be reached through MainActivity (PIN first) and closes itself when you leave it,
 * so coming back always asks for the PIN again.
 */
class AppListActivity : Activity() {

    private companion object {
        /** Longest time away on a system settings screen before the PIN is asked again. */
        const val SETTINGS_TRIP_LIMIT_MS = 2 * 60 * 1000L
    }

    private lateinit var store: PinStore
    private lateinit var statusText: TextView
    private lateinit var btnService: Button
    private lateinit var btnOverlay: Button
    private lateinit var btnAutoCheck: Button
    private lateinit var loadingText: TextView
    private lateinit var recycler: RecyclerView
    private lateinit var mainContent: View
    private lateinit var settingsPanel: View
    private lateinit var btnSettings: Button
    private var leftForSettingsAt = 0L

    /** True while one of our own screens (Change PIN) is open on top of this one. */
    private var inAppTrip = false
    private var checkingForUpdate = false
    private var protectionComplete = false
    private var dialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Session.unlocked) {
            sendBackToPinScreen()
            return
        }
        setContentView(R.layout.activity_app_list)
        store = PinStore(this)
        // Opening the list means any earlier update has finished or was cancelled.
        store.setRestoreAfterUpdate(false)

        statusText = findViewById(R.id.statusText)
        btnService = findViewById(R.id.btnService)
        btnOverlay = findViewById(R.id.btnOverlay)
        btnAutoCheck = findViewById(R.id.btnAutoCheck)
        loadingText = findViewById(R.id.loadingText)
        recycler = findViewById(R.id.appList)
        recycler.layoutManager = LinearLayoutManager(this)

        mainContent = findViewById(R.id.mainContent)
        settingsPanel = findViewById(R.id.settingsPanel)
        btnSettings = findViewById(R.id.btnSettings)
        // Always the version that is installed, so it is right after every update.
        findViewById<TextView>(R.id.versionText).text =
            getString(R.string.current_version, UpdateChecker.installedVersion(this))
        btnSettings.setOnClickListener { showSettings(true) }
        findViewById<Button>(R.id.btnSettingsBack).setOnClickListener { showSettings(false) }

        btnService.setOnClickListener { onServiceButton() }
        btnOverlay.setOnClickListener {
            Toast.makeText(this, R.string.overlay_switch_in_settings, Toast.LENGTH_LONG).show()
            openSystemScreen(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")),
                null
            )
        }
        findViewById<Button>(R.id.btnChangePin).setOnClickListener {
            inAppTrip = true
            startActivity(Intent(this, ChangePinActivity::class.java))
        }
        findViewById<Button>(R.id.btnCheckUpdates).setOnClickListener { checkForUpdates(manual = true) }
        btnAutoCheck.setOnClickListener {
            store.setUpdateCheckEnabled(!store.updateCheckEnabled())
            showAutoCheckState()
        }
        findViewById<Button>(R.id.btnSupport).setOnClickListener {
            dialog?.dismiss()
            dialog = Support.show(this)
        }

        showAutoCheckState()
        loadApps()
        if (store.updateCheckEnabled()) checkForUpdates(manual = false)
    }

    override fun onStart() {
        super.onStart()
        if (isFinishing) return
        // Change PIN was left in the middle (Home, standby): the session has ended.
        if (!Session.unlocked) {
            sendBackToPinScreen()
            return
        }
        inAppTrip = false
        if (leftForSettingsAt != 0L) {
            val away = SystemClock.elapsedRealtime() - leftForSettingsAt
            leftForSettingsAt = 0L
            if (away > SETTINGS_TRIP_LIMIT_MS) sendBackToPinScreen()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::recycler.isInitialized) refreshStatus()
    }

    override fun onStop() {
        super.onStop()
        // Leaving this screen (Home, standby, another app) closes it, so the PIN is needed again.
        // The exceptions are a short trip to the system settings or to our own Change PIN screen.
        if (leftForSettingsAt == 0L && !inAppTrip) finish()
    }

    override fun onDestroy() {
        dialog?.dismiss()
        if (isFinishing) Session.unlocked = false
        super.onDestroy()
    }

    /** Shows the Settings panel in place of the app list, or goes back to the list. */
    private fun showSettings(show: Boolean) {
        settingsPanel.visibility = if (show) View.VISIBLE else View.GONE
        mainContent.visibility = if (show) View.GONE else View.VISIBLE
        if (show) {
            findViewById<Button>(R.id.btnChangePin).requestFocus()
        } else {
            btnSettings.requestFocus()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Back closes the Settings panel first.
        if (::settingsPanel.isInitialized && settingsPanel.visibility == View.VISIBLE) {
            showSettings(false)
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun sendBackToPinScreen() {
        Session.unlocked = false
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun showAutoCheckState() {
        btnAutoCheck.setText(
            if (store.updateCheckEnabled()) R.string.auto_check_on else R.string.auto_check_off
        )
    }

    private fun refreshStatus() {
        val serviceOn = AppLockService.isEnabled(this)
        val overlayOn = Settings.canDrawOverlays(this)
        protectionComplete = serviceOn && overlayOn

        // Both buttons are always shown, so each permission can be switched on or off here.
        btnService.setText(if (serviceOn) R.string.service_on else R.string.service_off)
        btnOverlay.setText(if (overlayOn) R.string.overlay_on else R.string.overlay_off)

        when {
            !serviceOn -> {
                statusText.setText(R.string.status_service_off)
                statusText.setTextColor(getColor(R.color.warn))
            }
            !overlayOn -> {
                statusText.setText(R.string.status_overlay_off)
                statusText.setTextColor(getColor(R.color.warn))
            }
            else -> {
                statusText.setText(R.string.status_on)
                statusText.setTextColor(getColor(R.color.ok))
            }
        }
    }

    /**
     * With the one-time ADB permission the service is switched on or off right here.
     * Without it, the Accessibility list opens and the person flips the switch there.
     */
    private fun onServiceButton() {
        if (!AccessibilityToggle.canWrite(this)) {
            openAccessibilityList()
            return
        }
        if (!AppLockService.isEnabled(this)) {
            applyServiceToggle(true)
            return
        }
        dialog?.dismiss()
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.turn_off_title)
            .setMessage(R.string.turn_off_message)
            .setPositiveButton(R.string.btn_turn_off) { _, _ -> applyServiceToggle(false) }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun applyServiceToggle(enable: Boolean) {
        if (!AccessibilityToggle.setEnabled(this, enable)) {
            openAccessibilityList()
            return
        }
        Toast.makeText(
            this,
            if (enable) R.string.service_turned_on else R.string.service_turned_off,
            Toast.LENGTH_SHORT
        ).show()
        // Android needs a moment to start or stop the service before the state is right.
        for (delay in longArrayOf(600L, 2000L)) {
            btnService.postDelayed({ if (!isFinishing && !isDestroyed) refreshStatus() }, delay)
        }
    }

    private fun openAccessibilityList() {
        Toast.makeText(this, R.string.service_switch_in_settings, Toast.LENGTH_LONG).show()
        openSystemScreen(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    private fun openSystemScreen(primary: Intent, fallback: Intent?) {
        leftForSettingsAt = SystemClock.elapsedRealtime()
        for (candidate in listOfNotNull(primary, fallback)) {
            try {
                // The PIN was just entered, so do not ask for it again on the screen we open.
                candidate.resolveActivity(packageManager)?.packageName?.let {
                    AppLockService.unlockedPackage = it
                }
                startActivity(candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // This TV does not have that screen. Try the next one.
            }
        }
        leftForSettingsAt = 0L
        Toast.makeText(this, R.string.settings_unavailable, Toast.LENGTH_LONG).show()
    }

    // ------------------------------------------------------------ Updates

    /**
     * Looks on GitHub for a newer release. [manual] is true when the person pressed the button:
     * then every outcome is reported, and a version they said "Not now" to is offered again.
     */
    private fun checkForUpdates(manual: Boolean) {
        if (checkingForUpdate) return
        checkingForUpdate = true
        if (manual) Toast.makeText(this, R.string.checking_updates, Toast.LENGTH_SHORT).show()

        thread {
            val release = UpdateChecker.fetchLatest()
            runOnUiThread {
                checkingForUpdate = false
                if (isFinishing || isDestroyed) return@runOnUiThread
                val installed = UpdateChecker.installedVersion(this)
                if (release == null) {
                    if (manual) Toast.makeText(this, R.string.update_check_failed, Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                if (!UpdateChecker.isNewer(release.version, installed)) {
                    if (manual) {
                        Toast.makeText(this, getString(R.string.up_to_date, installed), Toast.LENGTH_LONG).show()
                    }
                    return@runOnUiThread
                }
                if (!manual && store.skippedVersion() == release.version) return@runOnUiThread
                showUpdateDialog(release, installed)
            }
        }
    }

    private fun showUpdateDialog(release: UpdateChecker.Release, installed: String) {
        dialog?.dismiss()
        dialog = AlertDialog.Builder(this)
            .setTitle(R.string.update_available_title)
            .setMessage(getString(R.string.update_available_message, release.version, installed))
            .setPositiveButton(R.string.btn_update_now) { _, _ -> startUpdate(release) }
            .setNegativeButton(R.string.btn_not_now) { _, _ -> store.setSkippedVersion(release.version) }
            .show()
    }

    private fun startUpdate(release: UpdateChecker.Release) {
        // Android asks the person to allow installing from this app once.
        if (Build.VERSION.SDK_INT >= 26 && !packageManager.canRequestPackageInstalls()) {
            Toast.makeText(this, R.string.allow_install, Toast.LENGTH_LONG).show()
            openSystemScreen(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")),
                null
            )
            return
        }

        val progress = AlertDialog.Builder(this)
            .setTitle(R.string.downloading_update)
            .setMessage(R.string.downloading_unknown)
            .setCancelable(false)
            .create()
        dialog?.dismiss()
        dialog = progress
        progress.show()

        thread {
            val file = File(cacheDir, "updates/TV.Lock.apk")
            val downloaded = UpdateChecker.download(release.apkUrl, file) { percent ->
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) {
                        progress.setMessage(
                            if (percent >= 0) "$percent%" else getString(R.string.downloading_unknown)
                        )
                    }
                }
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                progress.dismiss()
                if (downloaded && UpdateChecker.looksValid(this, file)) {
                    installApk(file)
                } else {
                    Toast.makeText(this, R.string.download_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun installApk(file: File) {
        // Android may switch the app lock service off during the update. Remember that it was on,
        // so it can be switched back on afterwards (needs the one-time ADB permission).
        store.setRestoreAfterUpdate(AppLockService.isEnabled(this))
        // Stay open while Android shows its confirmation screen.
        leftForSettingsAt = SystemClock.elapsedRealtime()
        try {
            installWithSession(file)
        } catch (e: Exception) {
            // The session install failed to start: fall back to handing the file to the installer.
            installWithViewIntent(file)
        }
    }

    /**
     * Installs the way app stores do. Android treats an app installed from a downloaded file as
     * "restricted" and blocks it from using accessibility services, which switches the app lock
     * off. Telling Android the source is not a file avoids that.
     */
    private fun installWithSession(file: File) {
        val installer = packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(packageName)
        if (Build.VERSION.SDK_INT >= 33) {
            params.setPackageSource(PackageInstaller.PACKAGE_SOURCE_OTHER)
        }
        if (Build.VERSION.SDK_INT >= 31) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }

        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            file.inputStream().use { input ->
                session.openWrite("TV.Lock.apk", 0, file.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val resultIntent = Intent(this, InstallResultReceiver::class.java).setPackage(packageName)
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pending = PendingIntent.getBroadcast(this, sessionId, resultIntent, flags)
            session.commit(pending.intentSender)
        }
    }

    private fun installWithViewIntent(file: File) {
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val install = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        openSystemScreen(install, null)
    }

    // ----------------------------------------------------------- App list

    private fun loadApps() {
        thread {
            val entries = queryApps()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                loadingText.visibility = View.GONE
                recycler.adapter = AppAdapter(entries) { entry ->
                    store.setLocked(entry.packageName, entry.locked)
                }
                // Everything on: start with the first app selected. Otherwise start on the
                // Settings button, where the missing permission can be switched on.
                if (settingsPanel.visibility != View.VISIBLE) {
                    if (protectionComplete) {
                        recycler.post { recycler.getChildAt(0)?.requestFocus() }
                    } else {
                        btnSettings.requestFocus()
                    }
                }
            }
        }
    }

    /** Every app that has an icon on the TV home screen. */
    private fun queryApps(): List<AppEntry> {
        val pm = packageManager
        val locked = store.lockedPackages()
        val found = LinkedHashMap<String, AppEntry>()
        // Settings, App info and uninstall are always protected, so they are not listed.
        val guarded = SystemGuard.packages(this)

        fun add(info: ResolveInfo) {
            val pkg = info.activityInfo?.packageName ?: return
            if (pkg == packageName || pkg in guarded || found.containsKey(pkg)) return
            val label = info.loadLabel(pm)?.toString() ?: pkg
            found[pkg] = AppEntry(pkg, label, info.loadIcon(pm), pkg in locked)
        }

        for (category in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)) {
            queryActivities(Intent(Intent.ACTION_MAIN).addCategory(category)).forEach { add(it) }
        }

        return found.values.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    @Suppress("DEPRECATION")
    private fun queryActivities(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            packageManager.queryIntentActivities(intent, 0)
        }
    }
}
