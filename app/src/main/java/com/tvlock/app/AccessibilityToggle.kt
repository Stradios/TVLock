package com.tvlock.app

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Turns the app lock service on or off without opening the system Settings.
 * Android only allows this after a one-time ADB command on the TV:
 *     adb shell pm grant com.tvlock.app android.permission.WRITE_SECURE_SETTINGS
 * Without it, the app sends the person to the Accessibility list instead.
 */
object AccessibilityToggle {

    fun canWrite(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED

    /** Returns true if the setting was written. */
    fun setEnabled(context: Context, enabled: Boolean): Boolean {
        if (!canWrite(context)) return false
        val me = ComponentName(context, AppLockService::class.java)
        val resolver = context.contentResolver
        return try {
            val current = Settings.Secure.getString(
                resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: ""
            val services = current.split(':')
                .filter { it.isNotEmpty() && ComponentName.unflattenFromString(it) != me }
                .toMutableList()
            if (enabled) services.add(me.flattenToString())

            Settings.Secure.putString(
                resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, services.joinToString(":")
            )
            Settings.Secure.putInt(
                resolver, Settings.Secure.ACCESSIBILITY_ENABLED, if (services.isEmpty()) 0 else 1
            )
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
