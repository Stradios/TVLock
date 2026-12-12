package com.tvlock.app

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** Looks for a newer release on GitHub and downloads its APK. */
object UpdateChecker {

    private const val LATEST_URL = "https://api.github.com/repos/Stradios/TVLock/releases/latest"
    private const val ALLOWED_PREFIX = "https://github.com/Stradios/TVLock/"

    class Release(val version: String, val apkUrl: String)

    /** Call from a background thread. Returns null if there is no release or the check failed. */
    fun fetchLatest(): Release? {
        return try {
            val conn = URL(LATEST_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.setRequestProperty("User-Agent", "TVLock-Android")
            try {
                if (conn.responseCode != 200) return null
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name")
                val assets = json.optJSONArray("assets") ?: return null
                var apkUrl = ""
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url")
                        break
                    }
                }
                if (tag.isEmpty() || !apkUrl.startsWith(ALLOWED_PREFIX)) null
                else Release(tag.trimStart('v', 'V'), apkUrl)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    fun installedVersion(context: Context): String =
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "0"
        } catch (e: Exception) {
            "0"
        }

    /** True if [remote] (like "1.2") is a higher version than [installed] (like "1.1"). */
    fun isNewer(remote: String, installed: String): Boolean {
        val a = numbers(remote)
        val b = numbers(installed)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun numbers(version: String): List<Int> =
        Regex("\\d+").findAll(version).mapNotNull { it.value.toIntOrNull() }.toList()

    /**
     * Call from a background thread. [onProgress] gets a percentage, or -1 if the size is unknown.
     * Returns true only if the whole file was downloaded.
     */
    fun download(url: String, dest: File, onProgress: (Int) -> Unit): Boolean {
        return try {
            dest.parentFile?.mkdirs()
            if (dest.exists()) dest.delete()
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            conn.setRequestProperty("User-Agent", "TVLock-Android")
            try {
                if (conn.responseCode != 200) return false
                val total = conn.contentLength.toLong()
                var done = 0L
                var lastPercent = -2
                conn.inputStream.use { input ->
                    dest.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            output.write(buffer, 0, n)
                            done += n
                            val percent = if (total > 0) (done * 100 / total).toInt() else -1
                            if (percent != lastPercent) {
                                lastPercent = percent
                                onProgress(percent)
                            }
                        }
                    }
                }
                total <= 0 || done == total
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Checks that the file is a real APK of this app before it is handed to the installer. */
    @Suppress("DEPRECATION")
    fun looksValid(context: Context, file: File): Boolean =
        try {
            file.length() > 0 &&
                context.packageManager.getPackageArchiveInfo(file.absolutePath, 0)?.packageName ==
                context.packageName
        } catch (e: Exception) {
            false
        }
}
