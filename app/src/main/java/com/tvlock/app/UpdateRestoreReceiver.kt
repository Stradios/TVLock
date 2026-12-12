package com.tvlock.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Runs right after TV Lock has been updated. If the app lock service was on before the update
 * (the app list notes this just before it starts the installer), it is switched back on.
 * Only works once the one-time ADB permission has been given, see AccessibilityToggle.
 */
class UpdateRestoreReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val store = PinStore(context)
        if (!store.restoreAfterUpdate()) return
        store.setRestoreAfterUpdate(false)
        AccessibilityToggle.setEnabled(context, true)
    }
}
