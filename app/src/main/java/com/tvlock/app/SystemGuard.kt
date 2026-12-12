package com.tvlock.app

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * The screens that can be used to switch TV Lock off: Settings, the "App info" screen with
 * Force stop, and the uninstall dialog. These always ask for the PIN and cannot be turned off
 * in the app list, so nobody can force-stop TV Lock without knowing the code.
 */
object SystemGuard {

    /** Package names used by most Android TV / Google TV versions, in case a lookup finds nothing. */
    private val KNOWN_PACKAGES = setOf(
        "com.android.settings",
        "com.android.tv.settings",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller"
    )

    @Volatile
    private var cached: Set<String>? = null

    fun packages(context: Context): Set<String> {
        cached?.let { return it }
        val pm = context.packageManager
        val self = Uri.parse("package:${context.packageName}")
        val probes = listOf(
            Intent(Settings.ACTION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, self),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            Intent(Intent.ACTION_DELETE, self),
            Intent(Intent.ACTION_UNINSTALL_PACKAGE, self)
        )

        val found = HashSet(KNOWN_PACKAGES)
        for (probe in probes) {
            for (info in queryActivities(pm, probe)) {
                info.activityInfo?.packageName?.let { found.add(it) }
            }
        }
        // Never guard ourselves, and never guard the generic "choose an app" dialog.
        found.remove(context.packageName)
        found.remove("android")

        val result: Set<String> = found
        cached = result
        return result
    }

    @Suppress("DEPRECATION")
    private fun queryActivities(pm: PackageManager, intent: Intent) = try {
        if (Build.VERSION.SDK_INT >= 33) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            pm.queryIntentActivities(intent, 0)
        }
    } catch (e: Exception) {
        emptyList()
    }
}
