package com.tvlock.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast

/**
 * Receives the outcome of an update installed through the PackageInstaller session in
 * AppListActivity. Android asks for the person's confirmation first; this passes that screen on.
 */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> showConfirmScreen(context, intent)

            // Success: the app is replaced and restarted by Android, nothing to do.
            // Aborted: the person pressed Cancel on the confirmation screen.
            PackageInstaller.STATUS_SUCCESS,
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit

            else -> {
                val reason = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                Toast.makeText(
                    context,
                    context.getString(R.string.install_failed, reason),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showConfirmScreen(context: Context, result: Intent) {
        val confirm = confirmIntent(result) ?: return
        // The PIN was entered in the app list a moment ago, so the installer screen
        // must not ask for it again.
        val installerPackage = confirm.component?.packageName
            ?: confirm.resolveActivity(context.packageManager)?.packageName
        if (installerPackage != null) AppLockService.unlockedPackage = installerPackage
        try {
            context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            Toast.makeText(
                context,
                context.getString(R.string.install_failed, e.message ?: ""),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    @Suppress("DEPRECATION")
    private fun confirmIntent(result: Intent): Intent? =
        if (Build.VERSION.SDK_INT >= 33) {
            result.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        } else {
            result.getParcelableExtra(Intent.EXTRA_INTENT)
        }
}
